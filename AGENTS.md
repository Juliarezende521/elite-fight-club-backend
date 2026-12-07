# Elite Fight Club — Backend

## Fontes e fluxo

- Consulte [PRODUCT_SPEC](../PRODUCT_SPEC.md), [ROADMAP](../ROADMAP.md) e [BACKLOG](../BACKLOG.md) vigentes antes de implementar regras de negócio. Use o PRODUCT_SPEC para regras aprovadas e o ROADMAP e BACKLOG para escopo, prioridade e dependências. Leve propostas, dúvidas e decisões pendentes à aprovação antes de tratá-las como regras.
- Consulte o [README](README.md) para arquitetura e comandos, o [plano S1–S2](../PLANO-CARD-S1-S2-SEGURANCA.md) e o [relatório S1–S3](../atualizacoes/card-s1-s2-s3/RELATORIO-CARD-S1-S2-S3.md) para decisões e regressões de segurança, e o [plano S5](../atualizacoes/s5-investigacao/PLANO-S5.md) para a evolução do banco.
- Trabalhe em um card por vez. Verifique o Git antes de editar, preserve alterações locais e solicite autorização para ampliar o escopo. Commits, pushes e merges exigem autorização explícita.
- Vincule implementação e testes ao card e à regra de negócio correspondente. Revise o próprio diff pelos sete critérios das instruções globais antes de concluir.

## Arquitetura

- Preserve o monólito modular em camadas. Em `Tic/Implementacao`, use `controller` para HTTP, validação de entrada e delegação, `service` para regras de negócio e autorização, `repository` para persistência, `model` para entidades e enums e `dto` para contratos de entrada e saída. Mantenha a lógica de negócio fora dos controllers.
- Reuse `security` para autenticação e autorização e `payments` para integração de pagamentos. Evolua de forma incremental. Microsserviços, CQRS, DDD e arquitetura hexagonal exigem justificativa e autorização.

## Segurança SaaS

- Isole todas as leituras e escritas por academia. Obtenha a identidade e a academia do contexto autenticado e validado no backend, reutilizando `PermissaoService` e os mecanismos existentes. Trate `academiaId` do cliente como entrada e valide sua relação com o contexto antes de qualquer uso.
- Verifique escopo e propriedade dos recursos, inclusive nas consultas e nos IDs de entidades relacionadas. Aplique no backend a matriz de ADMIN, PROFESSOR e ALUNO do PRODUCT_SPEC, independentemente das restrições da interface.
- Use DTOs para limitar dados expostos. Revise campos, filtros, contadores, erros e relatórios para evitar vazamentos indiretos. Cubra em testes de regressão acessos legítimos e recusas entre academias, perfis e proprietários.

## Banco de dados

- Preserve integridade referencial e histórico. Considere transações, concorrência e idempotência nas operações que alteram estado ou integram serviços externos.
- Antes de modificar uma migration existente, verifique o histórico de aplicação e obtenha autorização. Migrations, baseline e operações destrutivas em bancos reais exigem autorização específica.
- Siga o plano S5 e suas dependências entre branches, em especial a entrada da V22 da `professor-management` antes da aplicação de versões superiores em bancos persistentes. Mantenha `ddl-auto=update` restrito ao banco descartável do teste manual enquanto o S5 estiver pendente.

## Pagamentos

- Respeite as permissões financeiras do PRODUCT_SPEC. Preserve os valores históricos das cobranças emitidas e a integridade transacional. Garanta idempotência em criação, conciliação e processamento de webhooks.
- Valide a autenticidade dos webhooks e restrinja dados financeiros aos perfis e proprietários autorizados. Preserve credenciais fora do código, das respostas e dos logs. Use mock ou Asaas Sandbox em testes, com credenciais exclusivas do ambiente de desenvolvimento.

## Testes

- Use Java 21 e o Maven Wrapper conforme o README e o CI. Execute os testes relevantes antes de concluir e use `./mvnw clean verify` para a validação ampla quando aplicável.
- Cubra cenários positivos e negativos e crie regressões para bugs corrigidos. Preserve a força das asserções existentes. Informe separadamente testes unitários, de integração e verificações manuais, com os resultados e as limitações reais.

### Integração com PostgreSQL

- Cubra consultas financeiras complexas e consultas críticas para segurança ou isolamento multi-tenant com testes de integração em PostgreSQL real. Use Mockito e H2 como complemento e valide o comportamento específico do PostgreSQL no próprio banco.
- Nos testes financeiros, verifique a integridade dos valores, a ausência de duplicidade, a ordenação, as transações e a idempotência, quando aplicável.
- Nos testes de segurança, inclua o isolamento entre academias nos cenários positivos e negativos. Aplique a diretriz de regressão acima às correções de bugs sempre que tecnicamente viável.
- Priorize testes direcionados durante o desenvolvimento e execute a suíte completa antes da integração.
- Use testes reproduzíveis e isolados, com dados e credenciais exclusivos de ambientes de teste.
