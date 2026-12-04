# AMS - Sistema de Gestão Acadêmica

**Demo online:** https://joao-relvas.github.io/department-manager/ — versão de demonstração que corre só no browser (API simulada em `frontend/src/demo`, dados de exemplo que voltam ao início num separador novo). Contas: aluno `u100001`, regente `u200001`, assistente `u300001` (password `password123`) e administrador `admin` / `admin`.

Sistema de gestão académica para um departamento: unidades curriculares, avaliações, grupos, submissões, revisões de notas, notificações e mensagens internas, com login e permissões por papel (administrador, professor regente, professor assistente e aluno).

Para facilitar o teste do site, pode fazer login como **Administrador** utilizando:
- **username:** `admin`
- **senha:** `admin`

Assim, poderá adicionar pessoas ou visualizar elas. No entanto, administradores não podem mexer na estrutura das UCs. Para além disso, a senha de todos os usuários já criados no populate é `password123`.

Todas as informações e/ou ações relacionadas à uma UC em específico estão dentro da página da respetiva UC, que é acessada pela tabela que lista as UCs (basta clicar na UC que deseja ver).

O administrador deve associar um professor regente à cadeira. Este então associa alunos e professores assistentes, além de ser o único que pode alterar a estrutura da cadeira (recursos, avaliações, grupos). O professor assistente pode corrigir testes e projetos, e aprovar ou não revisões de testes.

O programa inclui um sistema de **Notificações** e mensagens internas. Para marcar uma notificação como "visualizada" basta clicar nela.

O histórico do workflow de revisão pode ser consultado pelo aluno na tab "avaliações" de cada UC.

Os grupos requerem que o professor regente escolha os alunos participantes de cada grupo, de modo a facilitar a imposição do limite de pessoas por grupo. Para avaliar o projeto de um grupo, basta avaliar apenas um dos membros que o compõem, que a nota é então distribuída a todos os elementos.

Todas as implementações são intuitivas, porém alguns pontos foram destacados para facilitar os testes.

---

## Pré-requisitos
- Java 17+
- Maven 3.8+
- Node.js 16+ e npm
- Docker + Docker Compose
- Git

---

## Subir banco de dados
```bash
docker-compose up -d
```
Configuração padrão:
- Porta: `7654` → `5432`
- Usuário: `postgres`
- Senha: `postgres`
- Banco: `dmsdb`

## Backend
```bash
cd backend
mvn clean install
mvn spring-boot:run
```

## Frontend
```bash
cd frontend
npm install
npm run dev
```

---

## Endpoints principais
- **Frontend:** http://localhost:5173
- **Backend:** http://localhost:8080
- **Banco:** localhost:7654

---

## Popular banco de dados
Para rodar o `populate.sql`, aceda o backend no terminal e rode o comando:
```bash
psql -h localhost -p 7654 -U postgres -d dmsdb -f populate.sql
```