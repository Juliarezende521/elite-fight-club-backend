package Tic.Implementacao.controller;

import Tic.Implementacao.model.Academia;
import Tic.Implementacao.model.Aluno;
import Tic.Implementacao.model.EventoGraduacao;
import Tic.Implementacao.model.Fatura;
import Tic.Implementacao.model.Graduacao;
import Tic.Implementacao.model.InscricaoGraduacao;
import Tic.Implementacao.model.MetodoPagamento;
import Tic.Implementacao.model.Pagamento;
import Tic.Implementacao.model.PerfilUsuario;
import Tic.Implementacao.model.StatusAcademia;
import Tic.Implementacao.model.StatusFatura;
import Tic.Implementacao.model.StatusPagamento;
import Tic.Implementacao.model.TipoAluno;
import Tic.Implementacao.model.TipoCobranca;
import Tic.Implementacao.model.Usuario;
import Tic.Implementacao.repository.PagamentoRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "EFC_BUG_FIN_01_POSTGRES", matches = "true")
@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "firebase.credentials.path=",
        "payment.provider=mock",
        "financeiro.notificacoes.enabled=false"
})
@Transactional
class RelatorioContabilPostgresIntegrationTest {

    private static final String BANCO = "efc_bug_fin_01";
    private static final String ROTA = "/api/relatorios/financeiro/contabil";
    private static final LocalDate INICIO = LocalDate.of(2035, 1, 1);
    private static final LocalDate FIM = INICIO.plusMonths(1).minusDays(1);
    private static final LocalDateTime LIMITE_INICIAL = INICIO.atStartOfDay();
    private static final LocalDateTime LIMITE_FINAL = FIM.plusDays(1).atStartOfDay();
    private static final LocalDateTime EMPATE = INICIO.plusDays(4).atTime(12, 0);

    @Autowired private WebApplicationContext context;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PagamentoRepository pagamentoRepository;

    private MockMvc mvc;
    private Academia academiaA;
    private Academia academiaB;
    private Aluno alunoA;
    private Usuario adminA;
    private Usuario adminB;
    private Usuario professorA;
    private Usuario usuarioAlunoA;
    private Long idLimiteInicial;
    private Long idFallback;
    private Long idEstorno;
    private Long idGraduacao;
    private Long idPendente;
    private Long idSemDatas;
    private Long idOutraAcademia;

    @DynamicPropertySource
    static void conectarAoPostgresDescartavel(DynamicPropertyRegistry registry) {
        String senha = Objects.requireNonNull(System.getenv("EFC_BUG_FIN_01_POSTGRES_PASSWORD"),
                "Defina a senha do PostgreSQL descartável conforme o roteiro BUG-FIN-01");
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://postgres-bug-fin-01:5432/" + BANCO);
        registry.add("spring.datasource.username", () -> BANCO);
        registry.add("spring.datasource.password", () -> senha);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @BeforeEach
    void prepararDados() {
        assertEquals(BANCO, jdbcTemplate.queryForObject("select current_database()", String.class));
        assertEquals(16, jdbcTemplate.queryForObject("show server_version_num", Integer.class) / 10000);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        academiaA = academia("Academia E2E A");
        academiaB = academia("Academia E2E B");
        alunoA = aluno("Aluno E2E A", "aluno-a", academiaA);
        Aluno alunoB = aluno("Aluno E2E B", "aluno-b", academiaB);
        adminA = usuario("admin-a", PerfilUsuario.ADMIN, academiaA, null);
        adminB = usuario("admin-b", PerfilUsuario.ADMIN, academiaB, null);
        professorA = usuario("professor-a", PerfilUsuario.PROFESSOR, academiaA, null);
        usuarioAlunoA = usuario("aluno-a", PerfilUsuario.ALUNO, academiaA, alunoA);

        Fatura faturaA = fatura(alunoA);
        InscricaoGraduacao inscricaoA = inscricao(alunoA);
        idGraduacao = pagamento(null, inscricaoA, StatusPagamento.PAGO, "70.00", EMPATE.plusDays(2), LIMITE_INICIAL);
        idLimiteInicial = pagamento(faturaA, null, StatusPagamento.PAGO, "10.00", LIMITE_INICIAL,
                LIMITE_INICIAL.minusDays(1));
        idFallback = pagamento(faturaA, null, StatusPagamento.PAGO, "20.00", null, EMPATE);
        idEstorno = pagamento(null, inscricaoA, StatusPagamento.ESTORNADO, "15.00", EMPATE, EMPATE.minusDays(1));
        idPendente = pagamento(faturaA, null, StatusPagamento.PENDENTE, "999.00", null, EMPATE.plusDays(1));
        idSemDatas = pagamento(faturaA, null, StatusPagamento.PAGO, "999.00", null, null);
        pagamento(faturaA, null, StatusPagamento.PAGO, "999.00", LIMITE_INICIAL.minusNanos(1000), LIMITE_INICIAL);
        pagamento(faturaA, null, StatusPagamento.PENDENTE, "999.00", LIMITE_FINAL, LIMITE_FINAL.minusDays(1));
        idOutraAcademia = pagamento(fatura(alunoB), null, StatusPagamento.PAGO, "410.00", EMPATE, EMPATE);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void consultaPostgresOrdenaPorDataEfetivaEIdSemDuplicarPagamentos() {
        List<Pagamento> pagamentos = pagamentoRepository.findParaRelatorioContabil(
                academiaA.getId(), LIMITE_INICIAL, LIMITE_FINAL);

        assertEquals(List.of(idLimiteInicial, idFallback, idEstorno, idPendente, idGraduacao),
                pagamentos.stream().map(Pagamento::getId).toList());
        assertNull(pagamentos.get(1).getPagoEm());
        assertEquals(EMPATE, pagamentos.get(1).getCriadoEm());
        assertEquals(pagamentos.get(0).getFatura().getId(), pagamentos.get(1).getFatura().getId());
        assertEquals(pagamentos.get(2).getInscricaoGraduacao().getId(), pagamentos.get(4).getInscricaoGraduacao().getId());
        Pagamento semDatas = entityManager.find(Pagamento.class, idSemDatas);
        assertNull(semDatas.getPagoEm());
        assertNull(semDatas.getCriadoEm());
        assertEquals(List.of(idOutraAcademia), pagamentoRepository.findParaRelatorioContabil(
                academiaB.getId(), LIMITE_INICIAL, LIMITE_FINAL).stream().map(Pagamento::getId).toList());
    }

    @Test
    void relatorioPrincipalPreservaOrdemTotaisEIsolamentoEntreAdmins() throws Exception {
        mvc.perform(autenticado(periodo(ROTA), adminA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academiaNome").value(academiaA.getNome()))
                .andExpect(jsonPath("$.lancamentos.length()").value(4))
                .andExpect(jsonPath("$.lancamentos[0].pagamentoId").value(idLimiteInicial))
                .andExpect(jsonPath("$.lancamentos[1].pagamentoId").value(idFallback))
                .andExpect(jsonPath("$.lancamentos[1].pagoEm").doesNotExist())
                .andExpect(jsonPath("$.lancamentos[2].pagamentoId").value(idEstorno))
                .andExpect(jsonPath("$.lancamentos[3].pagamentoId").value(idGraduacao))
                .andExpect(jsonPath("$.resumo.totalRecebidoBruto").value(100.0))
                .andExpect(jsonPath("$.resumo.totalEstornado").value(15.0))
                .andExpect(jsonPath("$.resumo.totalLiquido").value(85.0))
                .andExpect(jsonPath("$.resumo.quantidadePagamentos").value(3))
                .andExpect(jsonPath("$.resumo.quantidadeEstornos").value(1));

        mvc.perform(autenticado(periodo(ROTA), adminB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academiaNome").value(academiaB.getNome()))
                .andExpect(jsonPath("$.lancamentos.length()").value(1))
                .andExpect(jsonPath("$.lancamentos[0].pagamentoId").value(idOutraAcademia))
                .andExpect(jsonPath("$.resumo.totalLiquido").value(410.0));
    }

    @Test
    void resumosPorAlunoECompetenciaPreservamARegraDeDataDoRelatorio() throws Exception {
        mvc.perform(autenticado(get(ROTA + "/alunos").param("ano", "2035"), adminA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alunoId").value(alunoA.getId()))
                .andExpect(jsonPath("$[0].totalMensalidades").value(30.0))
                .andExpect(jsonPath("$[0].totalGraduacoes").value(70.0))
                .andExpect(jsonPath("$[0].totalPago").value(100.0))
                .andExpect(jsonPath("$[0].quantidadePagamentos").value(3));

        mvc.perform(autenticado(get(ROTA + "/competencias").param("ano", "2035"), adminA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12))
                .andExpect(jsonPath("$[0].competencia").value("2035-01"))
                .andExpect(jsonPath("$[0].totalBruto").value(80.0))
                .andExpect(jsonPath("$[0].totalEstornado").value(15.0))
                .andExpect(jsonPath("$[0].totalLiquido").value(65.0))
                .andExpect(jsonPath("$[0].quantidadePagamentos").value(2));
    }

    @Test
    void exportacoesCsvPreservamLancamentosEIsolamento() throws Exception {
        String principal = mvc.perform(autenticado(periodo(ROTA + ".csv"), adminA))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment;")))
                .andReturn().getResponse().getContentAsString();
        List<String> linhas = principal.lines().toList();
        assertEquals(5, linhas.size());
        assertTrue(linhas.getFirst().startsWith("Data do pagamento,Aluno,Documento,"));
        assertEquals(List.of("bug-fin-10.00", "bug-fin-20.00", "bug-fin-15.00", "bug-fin-70.00"),
                linhas.subList(1, linhas.size()).stream().map(linha -> linha.split(",", -1)[15]).toList());
        assertFalse(principal.contains("Aluno E2E B"));

        String porAluno = mvc.perform(autenticado(get(ROTA + "/alunos.csv").param("ano", "2035"), adminA))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment;")))
                .andReturn().getResponse().getContentAsString();
        assertEquals(2, porAluno.lines().count());
        assertTrue(porAluno.startsWith("Aluno,Documento,Total mensalidades,"));
        assertTrue(porAluno.contains("30.00,70.00,100.00,3"));
        assertFalse(porAluno.contains("Aluno E2E B"));
    }

    @Test
    void contratosContabeisRejeitamProfessorAlunoESessaoAnonima() throws Exception {
        for (String rota : List.of(ROTA, ROTA + "/alunos", ROTA + "/competencias", ROTA + ".csv", ROTA + "/alunos.csv")) {
            mvc.perform(autenticado(requisicaoContabil(rota), professorA)).andExpect(status().isForbidden());
            mvc.perform(autenticado(requisicaoContabil(rota), usuarioAlunoA)).andExpect(status().isForbidden());
            mvc.perform(requisicaoContabil(rota)).andExpect(status().isUnauthorized());
        }
    }

    private MockHttpServletRequestBuilder periodo(String rota) {
        return get(rota).param("inicio", INICIO.toString()).param("fim", FIM.toString());
    }

    private MockHttpServletRequestBuilder requisicaoContabil(String rota) {
        return rota.equals(ROTA) || rota.equals(ROTA + ".csv") ? periodo(rota) : get(rota).param("ano", "2035");
    }

    private MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder request, Usuario usuario) {
        return request.with(authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name())))));
    }

    private Academia academia(String nome) {
        Academia academia = new Academia();
        academia.setNome(nome);
        academia.setStatus(StatusAcademia.ATIVA);
        academia.setDataCriacao(LIMITE_INICIAL);
        entityManager.persist(academia);
        return academia;
    }

    private Aluno aluno(String nome, String email, Academia academia) {
        Aluno aluno = new Aluno();
        aluno.setNome(nome);
        aluno.setEmail(email + "@teste.invalid");
        aluno.setAcademia(academia);
        aluno.setTipoAluno(TipoAluno.TURMA);
        aluno.setValorMensalidade(new BigDecimal("150.00"));
        aluno.setDiaVencimento(10);
        aluno.setAtivo(true);
        entityManager.persist(aluno);
        return aluno;
    }

    private Usuario usuario(String nome, PerfilUsuario perfil, Academia academia, Aluno aluno) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(nome + "@teste.invalid");
        usuario.setFirebaseUid("bug-fin-01-" + nome);
        usuario.setPerfil(perfil);
        usuario.setAcademia(academia);
        usuario.setAluno(aluno);
        usuario.setAtivo(true);
        entityManager.persist(usuario);
        return usuario;
    }

    private Fatura fatura(Aluno aluno) {
        Fatura fatura = new Fatura();
        fatura.setAluno(aluno);
        fatura.setAcademia(aluno.getAcademia());
        fatura.setMesReferencia(INICIO);
        fatura.setDataVencimento(INICIO.plusDays(9));
        fatura.setValor(new BigDecimal("150.00"));
        fatura.setStatus(StatusFatura.PENDENTE);
        fatura.setCriadoEm(LIMITE_INICIAL);
        fatura.setAtualizadoEm(LIMITE_INICIAL);
        entityManager.persist(fatura);
        return fatura;
    }

    private InscricaoGraduacao inscricao(Aluno aluno) {
        EventoGraduacao evento = new EventoGraduacao();
        evento.setAcademia(academiaA);
        evento.setTitulo("Evento sintético BUG-FIN-01");
        evento.setDataEvento(INICIO.plusDays(20));
        evento.setHoraInicio(LocalTime.of(10, 0));
        evento.setHoraFim(LocalTime.of(11, 0));
        evento.setLocal("Sala de teste");
        evento.setInicioInscricoes(LIMITE_INICIAL);
        evento.setFimInscricoes(EMPATE);
        evento.setCriadoEm(LIMITE_INICIAL);
        evento.setAtualizadoEm(LIMITE_INICIAL);
        evento.setCriadoPor(adminA);
        entityManager.persist(evento);

        Graduacao graduacao = new Graduacao();
        graduacao.setNome("Amarela");
        graduacao.setCorHex("#FFFF00");
        graduacao.setOrdem(2);
        graduacao.setAcademia(academiaA);
        entityManager.persist(graduacao);

        InscricaoGraduacao inscricao = new InscricaoGraduacao();
        inscricao.setAcademia(academiaA);
        inscricao.setEvento(evento);
        inscricao.setAluno(aluno);
        inscricao.setGraduacaoDestino(graduacao);
        inscricao.setInscritoEm(LIMITE_INICIAL);
        inscricao.setValor(new BigDecimal("70.00"));
        entityManager.persist(inscricao);
        return inscricao;
    }

    private Long pagamento(Fatura fatura, InscricaoGraduacao inscricao, StatusPagamento statusPagamento,
                           String valor, LocalDateTime pagoEm, LocalDateTime criadoEm) {
        Pagamento pagamento = new Pagamento();
        pagamento.setFatura(fatura);
        pagamento.setInscricaoGraduacao(inscricao);
        pagamento.setAcademia(fatura == null ? inscricao.getAcademia() : fatura.getAcademia());
        pagamento.setTipoCobranca(fatura == null ? TipoCobranca.GRADUACAO : TipoCobranca.MENSALIDADE);
        pagamento.setMetodo(MetodoPagamento.DINHEIRO);
        pagamento.setStatus(statusPagamento);
        pagamento.setValor(new BigDecimal(valor));
        pagamento.setIdPagamentoExterno("bug-fin-" + valor);
        pagamento.setPagoEm(pagoEm);
        pagamento.setCriadoEm(criadoEm);
        entityManager.persist(pagamento);
        return pagamento.getId();
    }
}
