package com.luxurycars.infrastructure.gateway;

import com.luxurycars.adapters.gateway.PaymentGateway;
import com.luxurycars.domain.entity.Payment;
import com.luxurycars.domain.entity.PaymentMethod;
import com.luxurycars.domain.entity.PaymentStatus;
import com.luxurycars.infrastructure.persistence.PaymentEntity;
import com.luxurycars.infrastructure.persistence.SpringPaymentRepository;
import jakarta.persistence.EntityManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador exclusivamente demonstrativo. Nao movimenta dinheiro.
 * Cartoes usam tokens de teste; PAN/CVV nunca entram no servidor.
 * Pix estatico BR Code com chave ficticia .invalid e CRC16/CCITT-FALSE.
 * Confirmacao simulada fica no caso de uso, nao em uma consulta ao banco.
 * Referencia do formato: https://www.bcb.gov.br/estabilidadefinanceira/pix
 */
@Component
@Transactional
@RequiredArgsConstructor
public class PaymentGatewayImpl implements PaymentGateway {
    private final SpringPaymentRepository repository;
    private final EntityManager entityManager;

    @Override
    public Payment processCard(Long carId, BigDecimal amount, PaymentMethod method, String demoCardToken) {
        if (method != PaymentMethod.CREDIT_CARD && method != PaymentMethod.DEBIT_CARD) {
            throw new IllegalArgumentException("Forma de cartão inválida.");
        }
        if (!"demo-approved".equals(demoCardToken) && !"demo-declined".equals(demoCardToken)) {
            throw new IllegalArgumentException("Selecione um cartão de teste válido.");
        }
        Payment payment = new Payment(null, carId, amount, method, PaymentStatus.PENDING, null, null);
        if ("demo-approved".equals(demoCardToken)) {
            payment.approve();
        } else {
            payment.fail();
        }
        return save(payment);
    }

    @Override
    public Payment generatePix(Long carId, BigDecimal amount) {
        String txid = "LC" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 23).toUpperCase(Locale.ROOT);
        String merchant = field("00", "br.gov.bcb.pix")
                + field("01", "demo@luxury.invalid")
                + field("02", "SIMULACAO SEM VALOR");
        String payload = field("00", "01") + field("26", merchant)
                + field("52", "0000") + field("53", "986") + field("54", amount.toPlainString())
                + field("58", "BR") + field("59", "LUXURY CARS DEMO")
                + field("60", "SAO PAULO") + field("62", field("05", txid)) + "6304";
        payload += checksum(payload);
        return save(new Payment(null, carId, amount, PaymentMethod.PIX, PaymentStatus.PENDING,
                PixQrEncoder.encodePngBase64(payload), payload));
    }

    @Override
    public Optional<Payment> findById(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Payment> findByIdForUpdate(Long id) {
        return repository.findByIdForUpdate(id).map(entity -> {
            // O snapshot lido antes do lock do carro pode estar no cache da transacao.
            // Atualizar depois do lock preserva idempotencia em confirmacoes concorrentes.
            entityManager.refresh(entity);
            return toDomain(entity);
        });
    }

    @Override
    public Payment save(Payment payment) {
        PaymentEntity entity = payment.getId() == null ? new PaymentEntity()
                : repository.findById(payment.getId()).orElseThrow();
        entity.setCarId(payment.getCarId());
        entity.setAmount(payment.getAmount());
        entity.setMethod(payment.getMethod());
        entity.setStatus(payment.getStatus());
        entity.setQrCodeBase64(payment.getQrCodeBase64());
        entity.setPixCopyPaste(payment.getPixCopyPaste());
        return toDomain(repository.save(entity));
    }

    private Payment toDomain(PaymentEntity entity) {
        return new Payment(entity.getId(), entity.getCarId(), entity.getAmount(), entity.getMethod(),
                entity.getStatus(), entity.getQrCodeBase64(), entity.getPixCopyPaste());
    }

    private static String field(String id, String value) {
        int length = value.getBytes(StandardCharsets.UTF_8).length;
        if (length > 99) {
            throw new IllegalArgumentException("Campo Pix excede o tamanho permitido.");
        }
        return id + String.format(Locale.ROOT, "%02d", length) + value;
    }

    private static String checksum(String payload) {
        int crc = 0xFFFF;
        for (byte value : payload.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (value & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = ((crc << 1) ^ ((crc & 0x8000) == 0 ? 0 : 0x1021)) & 0xFFFF;
            }
        }
        return String.format(Locale.ROOT, "%04X", crc);
    }

    /**
     * Codificador local restrito a QR Model 2, versao 10, nivel L, mascara 0,
     * byte mode ASCII (capacidade 271 bytes). Mantem apenas as dependencias
     * do pom solicitado. Nao e um gerador QR generico nem faz chamadas externas.
     * 274 data codewords; 4 blocos (68,68,69,69); 18 ECC por bloco.
     */
    private static final class PixQrEncoder {
        private static final int VERSION = 10;
        private static final int SIZE = 17 + 4 * VERSION;
        private static final int DATA_WORDS = 274;
        private static final int ECC_WORDS = 18;
        private final boolean[][] modules = new boolean[SIZE][SIZE];
        private final boolean[][] functions = new boolean[SIZE][SIZE];

        static String encodePngBase64(String payload) {
            byte[] bytes = payload.getBytes(StandardCharsets.US_ASCII);
            if (bytes.length > 271 || !StandardCharsets.US_ASCII.newEncoder().canEncode(payload)) {
                throw new IllegalArgumentException("Conteúdo incompatível com o QR Pix demonstrativo.");
            }
            PixQrEncoder qr = new PixQrEncoder();
            qr.drawFunctionPatterns();
            qr.drawData(interleave(encodeData(bytes)));
            return qr.png();
        }

        private static byte[] encodeData(byte[] input) {
            List<Integer> bits = new ArrayList<>(DATA_WORDS * 8);
            appendBits(bits, 4, 4); // Byte mode.
            appendBits(bits, input.length, 16); // Versions 10..40.
            for (byte value : input) {
                appendBits(bits, value & 0xFF, 8);
            }
            appendBits(bits, 0, Math.min(4, DATA_WORDS * 8 - bits.size()));
            while (bits.size() % 8 != 0) {
                bits.add(0);
            }
            byte[] data = new byte[DATA_WORDS];
            int words = bits.size() / 8;
            for (int i = 0; i < bits.size(); i++) {
                data[i / 8] |= (byte) (bits.get(i) << (7 - i % 8));
            }
            for (int i = words; i < DATA_WORDS; i++) {
                data[i] = (byte) ((i - words) % 2 == 0 ? 0xEC : 0x11);
            }
            return data;
        }

        private static void appendBits(List<Integer> bits, int value, int count) {
            for (int i = count - 1; i >= 0; i--) {
                bits.add((value >>> i) & 1);
            }
        }

        private static byte[] interleave(byte[] data) {
            byte[][] blocks = new byte[4][];
            byte[][] parity = new byte[4][];
            int offset = 0;
            for (int block = 0; block < 4; block++) {
                int length = block < 2 ? 68 : 69;
                blocks[block] = Arrays.copyOfRange(data, offset, offset + length);
                parity[block] = reedSolomon(blocks[block]);
                offset += length;
            }
            byte[] result = new byte[DATA_WORDS + 4 * ECC_WORDS];
            int position = 0;
            for (int i = 0; i < 69; i++) {
                for (byte[] block : blocks) {
                    if (i < block.length) {
                        result[position++] = block[i];
                    }
                }
            }
            for (int i = 0; i < ECC_WORDS; i++) {
                for (byte[] block : parity) {
                    result[position++] = block[i];
                }
            }
            return result;
        }

        private static byte[] reedSolomon(byte[] data) {
            int[] generator = {1};
            int root = 1;
            for (int degree = 0; degree < ECC_WORDS; degree++) {
                int[] next = new int[generator.length + 1];
                for (int i = 0; i < generator.length; i++) {
                    next[i] ^= generator[i];
                    next[i + 1] ^= multiply(generator[i], root);
                }
                generator = next;
                root = multiply(root, 2);
            }
            int[] work = new int[data.length + ECC_WORDS];
            for (int i = 0; i < data.length; i++) {
                work[i] = data[i] & 0xFF;
            }
            for (int i = 0; i < data.length; i++) {
                int factor = work[i];
                for (int j = 0; j < generator.length; j++) {
                    work[i + j] ^= multiply(generator[j], factor);
                }
            }
            byte[] result = new byte[ECC_WORDS];
            for (int i = 0; i < ECC_WORDS; i++) {
                result[i] = (byte) work[data.length + i];
            }
            return result;
        }

        private static int multiply(int a, int b) {
            int result = 0;
            while (b != 0) {
                if ((b & 1) != 0) {
                    result ^= a;
                }
                a <<= 1;
                if ((a & 0x100) != 0) {
                    a ^= 0x11D;
                }
                b >>>= 1;
            }
            return result;
        }

        private void drawFunctionPatterns() {
            for (int i = 0; i < SIZE; i++) {
                function(6, i, i % 2 == 0);
                function(i, 6, i % 2 == 0);
            }
            finder(3, 3);
            finder(SIZE - 4, 3);
            finder(3, SIZE - 4);
            int[] centers = {6, 28, 50};
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    if ((row == 0 && col == 0) || (row == 0 && col == 2) || (row == 2 && col == 0)) {
                        continue;
                    }
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            function(centers[col] + dx, centers[row] + dy,
                                    Math.max(Math.abs(dx), Math.abs(dy)) != 1);
                        }
                    }
                }
            }
            drawFormat();
            int remainder = VERSION;
            for (int i = 0; i < 12; i++) {
                remainder = (remainder << 1) ^ ((remainder >>> 11) * 0x1F25);
            }
            int versionBits = (VERSION << 12) | remainder;
            for (int i = 0; i < 18; i++) {
                int a = SIZE - 11 + i % 3;
                int b = i / 3;
                function(a, b, bit(versionBits, i));
                function(b, a, bit(versionBits, i));
            }
        }

        private void finder(int x, int y) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dx = -4; dx <= 4; dx++) {
                    int xx = x + dx;
                    int yy = y + dy;
                    if (xx >= 0 && xx < SIZE && yy >= 0 && yy < SIZE) {
                        int distance = Math.max(Math.abs(dx), Math.abs(dy));
                        function(xx, yy, distance != 2 && distance != 4);
                    }
                }
            }
        }

        private void drawFormat() {
            int format = 8; // Nivel L (01), mascara 000.
            int remainder = format;
            for (int i = 0; i < 10; i++) {
                remainder = (remainder << 1) ^ ((remainder >>> 9) * 0x537);
            }
            int bits = ((format << 10) | remainder) ^ 0x5412;
            for (int i = 0; i <= 5; i++) {
                function(8, i, bit(bits, i));
            }
            function(8, 7, bit(bits, 6));
            function(8, 8, bit(bits, 7));
            function(7, 8, bit(bits, 8));
            for (int i = 9; i < 15; i++) {
                function(14 - i, 8, bit(bits, i));
            }
            for (int i = 0; i < 8; i++) {
                function(SIZE - 1 - i, 8, bit(bits, i));
            }
            for (int i = 8; i < 15; i++) {
                function(8, SIZE - 15 + i, bit(bits, i));
            }
            function(8, SIZE - 8, true);
        }

        private void drawData(byte[] data) {
            int position = 0;
            for (int right = SIZE - 1; right >= 1; right -= 2) {
                if (right == 6) {
                    right = 5;
                }
                for (int vertical = 0; vertical < SIZE; vertical++) {
                    boolean upwards = ((right + 1) & 2) == 0;
                    int y = upwards ? SIZE - 1 - vertical : vertical;
                    for (int j = 0; j < 2; j++) {
                        int x = right - j;
                        if (!functions[y][x]) {
                            boolean value = position < data.length * 8
                                    && bit(data[position / 8] & 0xFF, 7 - position % 8);
                            modules[y][x] = value ^ ((x + y) % 2 == 0);
                            position++;
                        }
                    }
                }
            }
        }

        private void function(int x, int y, boolean dark) {
            modules[y][x] = dark;
            functions[y][x] = true;
        }

        private static boolean bit(int value, int index) {
            return ((value >>> index) & 1) != 0;
        }

        private String png() {
            int scale = 6;
            int border = 4; // Quiet zone obrigatoria.
            int pixels = (SIZE + border * 2) * scale;
            BufferedImage image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_BYTE_BINARY);
            Graphics2D graphics = image.createGraphics();
            try {
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, pixels, pixels);
                graphics.setColor(Color.BLACK);
                for (int y = 0; y < SIZE; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        if (modules[y][x]) {
                            graphics.fillRect((x + border) * scale, (y + border) * scale, scale, scale);
                        }
                    }
                }
            } finally {
                graphics.dispose();
            }
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (!ImageIO.write(image, "png", output)) {
                    throw new IllegalStateException("Codificador PNG indisponível.");
                }
                return Base64.getEncoder().encodeToString(output.toByteArray());
            } catch (IOException exception) {
                throw new IllegalStateException("Não foi possível gerar o QR Code.", exception);
            }
        }
    }
}
