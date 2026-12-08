# 🏎️ Luxury Car Rental

![Status](https://img.shields.io/badge/Status-Ambiente%20Local-blue)
![Port](https://img.shields.io/badge/Porta-8080-green)
![AI Generated](https://img.shields.io/badge/Desenvolvido%20com-100%25%20IA%20(GTP%206%20Astra)-purple)

Plataforma web para vitrine, simulação e aluguel de veículos de luxo. Este projeto foi desenvolvido **100% com o uso de Inteligência Artificial por meio do modelo GTP 6 Astra**, desde a estruturação da arquitetura e regras de negócio até a construção das interfaces.

> **⚠️ Aviso de Ambiente:** Esta aplicação foi projetada e configurada exclusivamente para execução e testes em **ambiente local (`localhost`) na porta `8080`**. Não há ambiente de produção ou hospedagem externa ativa.

---

## ✨ Funcionalidades

- **Catálogo de Veículos de Luxo:** Exibição de modelos exclusivos com detalhes técnicos, categorias e valores de diária.
- **Fluxo de Reserva e Locação:** Simulação de períodos de aluguel, cálculo de valores e checkout integrado.
- **Interface Responsiva:** Navegação fluida e estilizada para desktop e dispositivos móveis.
- **Arquitetura Modular:** Separação clara entre camadas de apresentação, controle e regras de negócio.

---

## 🤖 Desenvolvimento 100% com IA (GTP 6 Astra)

Todo o código-fonte, organização de diretórios, templates visuais e fluxos da aplicação foram gerados por meio de engenharia de prompt e iterações assistidas pela IA **GTP 6 Astra**, explorando a capacidade de criação completa de uma aplicação web funcional de ponta a ponta.

---

## 🛠️ Tecnologias Utilizadas

- **Back-end:** Java / Spring Boot (Servidor embutido na porta `8080`)
- **Front-end:** HTML5, CSS3, JavaScript e Templates Thymeleaf
- **Gerenciador de Dependências:** Maven
- **Controle de Versão:** Git & GitHub

---

## 🚀 Como Executar e Testar Localmente

Siga os passos abaixo para rodar o projeto na sua máquina:

### 1. Pré-requisitos

Certifique-se de ter instalado em seu ambiente:
- [Git](https://git-scm.com/)
- [Java JDK 17+](https://www.oracle.com/java/technologies/downloads/)
- [Maven](https://maven.apache.org/) *(ou utilize o Maven Wrapper incluído no projeto)*

### 2. Clonar o repositório

```bash
git clone [https://github.com/Gusilvax/luxury-car-rental.git](https://github.com/Gusilvax/luxury-car-rental.git)
cd luxury-car-rental
```

### 3. Iniciar a aplicação

Execute o projeto pelo terminal na raiz do diretório:

```bash
./mvnw spring-boot:run
```

*(Caso utilize uma IDE como IntelliJ IDEA, Eclipse ou VS Code, basta abrir o projeto e executar a classe principal da aplicação).*

### 4. Acessar no navegador

Com o servidor iniciado, abra o navegador de sua preferência e acesse:

```text
http://localhost:8080
```

---

## 📁 Estrutura Básica do Projeto

```text
luxury-car-rental/
├── src/
│   ├── main/
│   │   ├── java/        # Lógica de negócio, controllers e modelos
│   │   └── resources/   # Templates HTML, arquivos estáticos (CSS/JS) e application.properties
│   └── test/            # Testes da aplicação
├── pom.xml              # Dependências e configurações do Maven
└── README.md            # Documentação do repositório
```

---

## 👤 Autor

Desenvolvido por **Gustavo Silva** ([@Gusilvax](https://github.com/Gusilvax)) com suporte integral da IA **GTP 6 Astra**.
