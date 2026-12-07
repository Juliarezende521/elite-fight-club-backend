package Tic.Implementacao.security;

import Tic.Implementacao.model.*;
import Tic.Implementacao.repository.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Matriz de isolamento: duas academias (A e B) e os três perfis.
 *
 * Cada teste descreve uma vulnerabilidade ou uma regra do card S1 + S2 + S3.
 * Antes da correção, os testes de vulnerabilidade falham; depois, todos passam.
 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IsolamentoMultiAcademiaIntegrationTest {

    private static final List<String> CAMPOS_SENSIVEIS =
            List.of("firebaseUid", "asaasCustomerId", "cpfOuCnpj", "codigoCheckInPublico");

    @Autowired private WebApplicationContext context;
    @Autowired private AcademiaRepository academiaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private PlanoRepository planoRepository;
    @Autowired private ModalidadeRepository modalidadeRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private PagamentoRepository pagamentoRepository;
    @Autowired private CheckInRepository checkInRepository;
    @Autowired private EventoGraduacaoRepository eventoGraduacaoRepository;
    @Autowired private NotificacaoRepository notificacaoRepository;
    @Autowired private GraduacaoRepository graduacaoRepository;
    @Autowired private InscricaoGraduacaoRepository inscricaoGraduacaoRepository;
    @Autowired private EventoGraduacaoPrajiedRepository prajiedRepository;
    @Autowired private AgendaPersonalRepository agendaPersonalRepository;
    @Autowired private HorarioTurmaRepository horarioTurmaRepository;
    @Autowired private AulaPersonalRepository aulaPersonalRepository;

    private MockMvc mvc;
    private final String sfx = UUID.randomUUID().toString().substring(0, 8);

    private Usuario adminA, profA, alunoA1, alunoA2, adminB, profB, alunoB1;
    private Aluno a1, a2, b1;
    private Professor professorA;
    private Modalidade modalidadeA;
    private Fatura faturaA1, faturaA2, faturaB1;
    private EventoGraduacao eventoA, eventoB;
    private Notificacao notificacaoCobranca, notificacaoAviso;
    private Graduacao graduacaoA;
    private Modalidade outraModalidadeA;

    @BeforeAll
    void prepararDados() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        Academia academiaA = academia("A");
        Academia academiaB = academia("B");

        Plano planoA = plano(academiaA);
        Plano planoB = plano(academiaB);
        modalidadeA = modalidade(academiaA);
        Modalidade modalidadeB = modalidade(academiaB);

        a1 = aluno("AlunoA1", academiaA, planoA, modalidadeA);
        a2 = aluno("AlunoA2", academiaA, planoA, modalidadeA);
        b1 = aluno("AlunoB1", academiaB, planoB, modalidadeB);
        professorA = professor("ProfA", academiaA);
        Professor professorB = professor("ProfB", academiaB);

        adminA = usuario("adminA", PerfilUsuario.ADMIN, academiaA, null, null);
        profA = usuario("profA", PerfilUsuario.PROFESSOR, academiaA, null, professorA);
        alunoA1 = usuario("alunoA1", PerfilUsuario.ALUNO, academiaA, a1, null);
        alunoA2 = usuario("alunoA2", PerfilUsuario.ALUNO, academiaA, a2, null);
        adminB = usuario("adminB", PerfilUsuario.ADMIN, academiaB, null, null);
        profB = usuario("profB", PerfilUsuario.PROFESSOR, academiaB, null, professorB);
        alunoB1 = usuario("alunoB1", PerfilUsuario.ALUNO, academiaB, b1, null);

        faturaA1 = fatura(a1);
        faturaA2 = fatura(a2);
        faturaB1 = fatura(b1);
        pagamento(faturaA1);
        pagamento(faturaA2);
        pagamento(faturaB1);

        checkIn(a1);
        checkIn(b1);

        eventoA = evento(academiaA, adminA);
        eventoB = evento(academiaB, adminB);

        graduacaoA = graduacao(academiaA);
        outraModalidadeA = modalidade(academiaA);
        inscricao(eventoA, a1, graduacaoA, StatusInscricaoGraduacao.PENDENTE_PAGAMENTO);
        inscricao(eventoA, a2, graduacaoA, StatusInscricaoGraduacao.EXPIRADA);

        notificacaoCobranca = notificacao(alunoA1, a1, TipoNotificacao.MENSALIDADE_ATRASADA, "Cobranca-" + sfx);
        notificacaoAviso = notificacao(alunoA1, a1, TipoNotificacao.AVISO_GERAL, "Aviso-" + sfx);
    }

    // ---------------------------------------------------------------- S1: legado

    @Test
    void s1_rotasLegadasRetornam410ParaAdminE403ParaOsDemaisSemAlterarDados() throws Exception {
        long checkInsAntes = checkInRepository.count();
        List<Object[]> rotas = List.of(
                new Object[]{HttpMethod.GET, "/aulas"}, new Object[]{HttpMethod.GET, "/aulas/1"},
                new Object[]{HttpMethod.POST, "/aulas"}, new Object[]{HttpMethod.PATCH, "/aulas/1"},
                new Object[]{HttpMethod.DELETE, "/aulas/1"},
                new Object[]{HttpMethod.GET, "/aulas_particulares"}, new Object[]{HttpMethod.GET, "/aulas_particulares/1"},
                new Object[]{HttpMethod.POST, "/aulas_particulares"}, new Object[]{HttpMethod.PATCH, "/aulas_particulares/1"},
                new Object[]{HttpMethod.DELETE, "/aulas_particulares/1"},
                new Object[]{HttpMethod.GET, "/horarios"}, new Object[]{HttpMethod.GET, "/horarios/1"},
                new Object[]{HttpMethod.POST, "/horarios"}, new Object[]{HttpMethod.PATCH, "/horarios/1"},
                new Object[]{HttpMethod.DELETE, "/horarios/1"},
                new Object[]{HttpMethod.GET, "/turmas"}, new Object[]{HttpMethod.GET, "/turmas/1"},
                new Object[]{HttpMethod.POST, "/turmas"}, new Object[]{HttpMethod.PATCH, "/turmas/1"},
                new Object[]{HttpMethod.DELETE, "/turmas/1"},
                new Object[]{HttpMethod.GET, "/campeonatos"}, new Object[]{HttpMethod.GET, "/campeonatos/1"},
                new Object[]{HttpMethod.POST, "/campeonatos"}, new Object[]{HttpMethod.PATCH, "/campeonatos/1"},
                new Object[]{HttpMethod.DELETE, "/campeonatos/1"},
                new Object[]{HttpMethod.GET, "/dashboard-preferencias"}, new Object[]{HttpMethod.GET, "/dashboard-preferencias/1"},
                new Object[]{HttpMethod.GET, "/dashboard-preferencias/usuario/1"},
                new Object[]{HttpMethod.POST, "/dashboard-preferencias"},
                new Object[]{HttpMethod.PUT, "/dashboard-preferencias/usuario/1"},
                new Object[]{HttpMethod.PATCH, "/dashboard-preferencias/1"},
                new Object[]{HttpMethod.DELETE, "/dashboard-preferencias/1"},
                new Object[]{HttpMethod.GET, "/api/checkins"}, new Object[]{HttpMethod.GET, "/api/checkins/1"},
                new Object[]{HttpMethod.GET, "/api/checkins/aluno/" + a1.getId()},
                new Object[]{HttpMethod.GET, "/api/checkins/aluno/" + a1.getId() + "/dashboard"},
                new Object[]{HttpMethod.POST, "/api/checkins"},
                new Object[]{HttpMethod.POST, "/api/checkins/aluno/" + a1.getId()},
                new Object[]{HttpMethod.PATCH, "/api/checkins/999999"},
                new Object[]{HttpMethod.DELETE, "/api/checkins/999999"}
        );
        assertEquals(40, rotas.size());

        StringBuilder falhas = new StringBuilder();
        for (Object[] rota : rotas) {
            HttpMethod metodo = (HttpMethod) rota[0];
            String url = (String) rota[1];
            esperar(falhas, adminA, metodo, url, 410);
            esperar(falhas, profA, metodo, url, 403);
            esperar(falhas, alunoB1, metodo, url, 403);
        }
        assertEquals("", falhas.toString(), "Rotas legadas com status inesperado:\n" + falhas);
        assertEquals(checkInsAntes, checkInRepository.count(), "Rota legada alterou check-ins");
    }

    @Test
    void s1_alunoDeOutraAcademiaNaoLeCheckInsGlobais() throws Exception {
        MvcResult r = chamar(alunoB1, get("/api/checkins"));
        assertFalse(r.getResponse().getContentAsString().contains("AlunoA1-" + sfx),
                "Aluno da academia B leu check-in da academia A");
    }

    @Test
    void s1_outrosMetodosECaminhosNaoContornamRotasLegadas() throws Exception {
        // HEAD é atendido pelos mapeamentos GET; barra final e verbo não mapeado também caem no bloqueio.
        assertStatus(alunoB1, head("/api/checkins"), 403);
        assertStatus(alunoB1, get("/api/checkins/"), 403);
        assertStatus(alunoB1, get("/api/checkins/registrar"), 403);
        assertStatus(alunoB1, put("/campeonatos/1").contentType(MediaType.APPLICATION_JSON).content("{}"), 403);
        assertStatus(adminA, head("/turmas"), 410);
    }

    // ---------------------------------------------------------------- S2: aluno x colega

    @Test
    void s2_alunoNaoListaNemConsultaOutrosAlunos() throws Exception {
        assertStatus(alunoA1, get("/api/alunos"), 403);
        assertStatus(alunoA1, get("/api/alunos/" + a2.getId()), 403);
        assertStatus(alunoA1, get("/api/alunos/modalidade/" + modalidadeA.getId()), 403);
        assertStatus(alunoA1, get("/api/alunos/tipo-modalidade/TURMA"), 403);
        assertStatus(alunoA1, get("/api/alunos/" + a1.getId()), 200);
    }

    @Test
    void s2_alunoNaoVeFaturasDeColega() throws Exception {
        assertStatus(alunoA1, get("/api/faturas"), 403);
        assertStatus(alunoA1, get("/api/faturas/aluno/" + a2.getId()), 403);

        MvcResult proprias = chamar(alunoA1, get("/api/faturas/aluno/" + a1.getId()));
        assertEquals(200, proprias.getResponse().getStatus());
        assertFalse(proprias.getResponse().getContentAsString().contains("AlunoA2-" + sfx));
    }

    @Test
    void s2_alunoConsultaAsPropriasFaturasPorMe() throws Exception {
        MvcResult r = chamar(alunoA1, get("/api/alunos/me/faturas"));
        assertEquals(200, r.getResponse().getStatus());
        String corpo = r.getResponse().getContentAsString();
        assertTrue(corpo.contains("\"id\":" + faturaA1.getId()), corpo);
        assertFalse(corpo.contains("\"id\":" + faturaA2.getId()), corpo);
    }

    @Test
    void s2_alunoNaoGeraNemCancelaFatura() throws Exception {
        assertStatus(alunoA1, post("/api/faturas/aluno/" + a1.getId() + "/mensal/2030-01"), 403);
        assertStatus(alunoA1, post("/api/faturas/mensais/2030-01"), 403);
        assertStatus(alunoA1, patch("/api/faturas/" + faturaA2.getId() + "/cancelar"), 403);
    }

    @Test
    void s2_alunoNaoVePagamentosNemGeraPixDeColega() throws Exception {
        assertStatus(alunoA1, get("/api/faturas/" + faturaA2.getId() + "/pagamentos"), 403);
        assertStatus(alunoA1, post("/api/faturas/" + faturaA2.getId() + "/pix"), 403);
        assertStatus(alunoA1, get("/api/faturas/" + faturaA1.getId() + "/pagamentos"), 200);
    }

    @Test
    void s2_alunoNaoVeDadosAdministrativosDeGraduacaoNemAgenda() throws Exception {
        String hoje = LocalDate.now().toString();
        assertStatus(alunoA1, get("/api/eventos-graduacao"), 403);
        assertStatus(alunoA1, get("/api/eventos-graduacao/" + eventoA.getId()), 403);
        assertStatus(alunoA1, get("/api/eventos-graduacao/" + eventoA.getId() + "/convites"), 403);
        assertStatus(alunoA1, get("/api/eventos-graduacao/" + eventoA.getId() + "/inscricoes"), 403);
        assertStatus(alunoA1, get("/api/graduacoes/elegiveis"), 403);
        assertStatus(alunoA1, get("/api/agenda/professores/" + professorA.getId()).param("data", hoje), 403);
        assertStatus(alunoA1, get("/api/aulas/professores/" + professorA.getId()).param("data", hoje), 403);
        assertStatus(alunoA1, get("/api/aulas/turmas/999999/sessao-check-in"), 403);
        assertStatus(alunoA1, get("/api/aulas/personais/999999/sessao-check-in"), 403);
    }

    @Test
    void s2_professorContinuaComAcessoPedagogico() throws Exception {
        String hoje = LocalDate.now().toString();
        assertStatus(profA, get("/api/alunos"), 200);
        assertStatus(profA, get("/api/eventos-graduacao"), 200);
        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/inscricoes"), 200);
        assertStatus(profA, get("/api/graduacoes/elegiveis"), 200);
        assertStatus(profA, get("/api/agenda/professores/" + professorA.getId()).param("data", hoje), 200);
        assertStatus(profA, get("/api/aulas/professores/" + professorA.getId()).param("data", hoje), 200);
    }

    @Test
    void s2_alunoContinuaComAcessoAoCatalogoDaAcademia() throws Exception {
        assertStatus(alunoA1, get("/modalidades"), 200);
        assertStatus(alunoA1, get("/api/planos"), 200);
        assertStatus(alunoA1, get("/api/graduacoes"), 200);
    }

    // ---------------------------------------------------------------- S2: DN5 financeiro só ADMIN

    @Test
    void dn5_professorNaoAcessaFinanceiroAdministrativo() throws Exception {
        assertStatus(profA, get("/api/faturas"), 403);
        assertStatus(profA, get("/api/faturas/aluno/" + a1.getId()), 403);
        assertStatus(profA, get("/api/faturas/" + faturaA1.getId() + "/pagamentos"), 403);
        assertStatus(profA, post("/api/faturas/mensais/2030-01"), 403);
        assertStatus(profA, patch("/api/faturas/" + faturaA1.getId() + "/cancelar"), 403);
        assertStatus(profA, get("/api/relatorios/financeiro/mensal").param("ano", "2030").param("mes", "1"), 403);
        assertStatus(profA, get("/api/alunos/" + a1.getId() + "/preferencia-pagamento"), 403);
    }

    @Test
    void dn5_professorVeAlunosSemCamposFinanceiros() throws Exception {
        chamarEsperando(profA, get("/api/alunos/" + a1.getId()), 200)
                .andExpect(jsonPath("$.nome").value("AlunoA1-" + sfx))
                .andExpect(jsonPath("$.valorMensalidade").doesNotExist())
                .andExpect(jsonPath("$.diaVencimento").doesNotExist());
        chamarEsperando(adminA, get("/api/alunos/" + a1.getId()), 200)
                .andExpect(jsonPath("$.valorMensalidade").exists())
                .andExpect(jsonPath("$.diaVencimento").value(10));
    }

    @Test
    void dn5_professorVeDashboardDoAlunoSemBlocoFinanceiro() throws Exception {
        chamarEsperando(profA, get("/api/alunos/" + a1.getId() + "/dashboard"), 200)
                .andExpect(jsonPath("$.financeiro").doesNotExist())
                .andExpect(jsonPath("$.preferenciaPagamento").doesNotExist());
    }

    @Test
    void dn5_professorNaoVeNotificacoesFinanceirasNoRelatorio() throws Exception {
        String aviso = "\"id\":" + notificacaoAviso.getId() + ",";
        String cobranca = "\"id\":" + notificacaoCobranca.getId() + ",";
        String doProfessor = chamar(profA, get("/api/notificacoes/relatorio")).getResponse().getContentAsString();
        assertTrue(doProfessor.contains(aviso), doProfessor);
        assertFalse(doProfessor.contains(cobranca), "Professor viu notificação de cobrança: " + doProfessor);

        String doAdmin = chamar(adminA, get("/api/notificacoes/relatorio")).getResponse().getContentAsString();
        assertTrue(doAdmin.contains(cobranca), doAdmin);
    }

    @Test
    void dn5_adminMantemAcessoFinanceiro() throws Exception {
        assertStatus(adminA, get("/api/faturas"), 200);
        assertStatus(adminA, get("/api/faturas/aluno/" + a1.getId()), 200);
        assertStatus(adminA, get("/api/faturas/" + faturaA1.getId() + "/pagamentos"), 200);
        assertStatus(adminA, get("/api/relatorios/financeiro/mensal").param("ano", "2030").param("mes", "1"), 200);
    }

    // ---------------------------------------------------------------- N10: professor sem decisões financeiras

    @Test
    void n10_professorNaoAlteraMensalidadeVencimentoNemPlanoNaEdicao() throws Exception {
        String base = "{\"nome\":\"AlunoA2-" + sfx + "\",\"email\":\"alunoa2-" + sfx + "@teste.local\","
                + "\"tipoAluno\":\"TURMA\",\"ativo\":true,\"modalidadeIds\":[" + modalidadeA.getId() + "]";
        // A4: valor e vencimento enviados pelo professor são ignorados (antes: 403 quando diferente = oráculo).
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(base + ",\"valorMensalidade\":10.00}"), 200);
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(base + ",\"diaVencimento\":20}"), 200);

        // Campos financeiros ausentes: o professor edita o restante e os valores do ADMIN são mantidos.
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(base + "}"), 200);
        Aluno depois = alunoRepository.findById(a2.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("150.00").compareTo(depois.getValorMensalidade()));
        assertEquals(10, depois.getDiaVencimento());
        assertNotNull(depois.getPlano());
    }

    @Test
    void n10_professorNaoCriaAlunoComValorPersonalizado() throws Exception {
        String corpo = "{\"nome\":\"Novo\",\"email\":\"novo-" + sfx + "@teste.local\",\"senhaInicial\":\"Senha123\","
                + "\"tipoAluno\":\"TURMA\",\"diaVencimento\":5,\"planoId\":" + a1.getPlano().getId()
                + ",\"valorMensalidade\":99.00}";
        assertStatus(profA, post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content(corpo), 403);
    }

    @Test
    void n10_somenteAdminCriaOuAlteraPlanos() throws Exception {
        String plano = "{\"tipo\":\"TURMA\",\"quantidadeAulasSemana\":2,\"valor\":10.00}";
        assertStatus(profA, post("/api/planos").contentType(MediaType.APPLICATION_JSON).content(plano), 403);
        assertStatus(profA, put("/api/planos/" + a1.getPlano().getId()).contentType(MediaType.APPLICATION_JSON).content(plano), 403);
        assertStatus(profA, patch("/api/planos/" + a1.getPlano().getId() + "/status").param("ativo", "false"), 403);
        assertStatus(alunoA1, post("/api/planos").contentType(MediaType.APPLICATION_JSON).content(plano), 403);
        assertStatus(profA, get("/api/planos"), 200);
    }

    // ---------------------------------------------------------------- N11: preço visível, arrecadação não

    @Test
    void n11_professorVeRelatoriosDeGraduacaoSemArrecadacaoNemPagamentos() throws Exception {
        chamarEsperando(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio"), 200)
                .andExpect(jsonPath("$.titulo").value("Evento-A-" + sfx))
                .andExpect(jsonPath("$.receitaBruta").doesNotExist())
                .andExpect(jsonPath("$.receitaLiquida").doesNotExist())
                .andExpect(jsonPath("$.valoresPendentes").doesNotExist())
                .andExpect(jsonPath("$.inscricoesPagas").doesNotExist());
        chamarEsperando(adminA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio"), 200)
                .andExpect(jsonPath("$.receitaBruta").exists());

        chamarEsperando(profA, get("/api/relatorios/graduacoes"), 200)
                .andExpect(jsonPath("$.receitaBruta").doesNotExist())
                .andExpect(jsonPath("$.totalPagos").doesNotExist());
        chamarEsperando(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/painel"), 200)
                .andExpect(jsonPath("$.totalPagos").doesNotExist());

        assertStatus(profA, get("/api/relatorios/graduacoes/financeiro"), 403);
        assertStatus(adminA, get("/api/relatorios/graduacoes/financeiro"), 200);

        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio/participantes"), 200);
        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio/participantes")
                .param("statusPagamento", "PAGO"), 403);
    }

    // ---------------------------------------------------------------- N12: vencimento é do ADMIN

    @Test
    void n12_professorNaoDefineVencimentoECadastroExigeVencimentoPadraoNoPlano() throws Exception {
        String base = "{\"nome\":\"Novo12\",\"email\":\"novo12-" + sfx + "@teste.local\",\"senhaInicial\":\"Senha123\","
                + "\"tipoAluno\":\"TURMA\",\"planoId\":" + a1.getPlano().getId()
                + ",\"modalidadeIds\":[" + modalidadeA.getId() + "]";
        assertStatus(profA, post("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .content(base + ",\"diaVencimento\":5}"), 403);
        // O plano da massa não tem vencimento padrão: o cadastro pelo professor é recusado antes do Firebase.
        assertStatus(profA, post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content(base + "}"), 400);
    }

    // ---------------------------------------------------------------- N14 + regra geral: alterações contratuais

    @Test
    void n14_somenteAdminInativaOuReativaAlunoEAlteraContrato() throws Exception {
        String comum = "\"nome\":\"AlunoA2-" + sfx + "\",\"email\":\"alunoa2-" + sfx + "@teste.local\"";
        String modalidades = "\"modalidadeIds\":[" + modalidadeA.getId() + "]";
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{" + comum + ",\"tipoAluno\":\"TURMA\",\"ativo\":false," + modalidades + "}"), 403);
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{" + comum + ",\"tipoAluno\":\"PERSONAL\",\"ativo\":true," + modalidades + "}"), 403);
        assertStatus(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{" + comum + ",\"tipoAluno\":\"TURMA\",\"ativo\":true,\"modalidadeIds\":["
                        + modalidadeA.getId() + "," + outraModalidadeA.getId() + "]}"), 403);
        assertStatus(profA, put("/api/alunos/" + a2.getId() + "/modalidades").contentType(MediaType.APPLICATION_JSON)
                .content("{" + modalidades + "}"), 403);
        assertStatus(profA, delete("/api/alunos/" + a2.getId()), 403);
        assertTrue(alunoRepository.findById(a2.getId()).orElseThrow().getAtivo());

        // ADMIN inativa e reativa (devolve o estado original para os demais testes).
        String admin = "{" + comum + ",\"tipoAluno\":\"TURMA\",\"valorMensalidade\":150.00,\"diaVencimento\":10,"
                + "\"planoId\":" + a2.getPlano().getId() + "," + modalidades;
        assertStatus(adminA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(admin + ",\"ativo\":false}"), 200);
        assertFalse(alunoRepository.findById(a2.getId()).orElseThrow().getAtivo());
        assertStatus(adminA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(admin + ",\"ativo\":true}"), 200);
        assertTrue(alunoRepository.findById(a2.getId()).orElseThrow().getAtivo());
    }

    // ---------------------------------------------------------------- N15: preço de inscrição é do ADMIN

    @Test
    void n15_professorConsultaMasNaoDefinePrecoDeGraduacaoNemDeEvento() throws Exception {
        String grad = "{\"nome\":\"Azul-" + sfx + "\",\"corHex\":\"#0000FF\",\"ordem\":%d,\"checkinsNecessarios\":10,"
                + "\"tempoMinimoMeses\":3,\"valorPadraoGraduacao\":%s}";
        assertStatus(profA, post("/api/graduacoes").contentType(MediaType.APPLICATION_JSON)
                .content(String.format(grad, 7, "0")), 403);
        assertStatus(profA, put("/api/graduacoes/" + graduacaoA.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(grad, 5, "99.00")), 403);
        assertStatus(profA, put("/api/graduacoes/" + graduacaoA.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(grad, 5, "50.00")), 403); // N16: mesmo sem mudar o preço, a estrutura é do ADMIN

        String item = "{\"graduacaoDestinoId\":" + graduacaoA.getId() + "%s}";
        assertStatus(profA, post("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds")
                .contentType(MediaType.APPLICATION_JSON).content(String.format(item, ",\"valor\":99.00")), 403);
        MvcResult criado = chamar(profA, post("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds")
                .contentType(MediaType.APPLICATION_JSON).content(String.format(item, "")));
        assertEquals(200, criado.getResponse().getStatus(), criado.getResponse().getContentAsString());
        String corpo = criado.getResponse().getContentAsString();
        assertTrue(corpo.contains("\"valor\":50"), "Item deve usar o preço padrão do ADMIN: " + corpo);
        String itemId = corpo.replaceAll(".*\"id\":(\\d+).*", "$1");
        assertStatus(profA, put("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds/" + itemId)
                .contentType(MediaType.APPLICATION_JSON).content(String.format(item, ",\"valor\":10.00")), 403);

        assertStatus(profA, get("/api/graduacoes/" + graduacaoA.getId()), 200);
        assertStatus(profA, patch("/api/eventos-graduacao/" + eventoA.getId() + "/cancelar"), 403);
    }

    // ---------------------------------------------------------------- N16: estrutura de graduações é do ADMIN

    @Test
    void n16_professorApenasConsultaEstruturaDeGraduacoes() throws Exception {
        String id = String.valueOf(graduacaoA.getId());
        assertStatus(profA, get("/api/graduacoes"), 200);
        assertStatus(profA, get("/api/graduacoes/" + id), 200);
        assertStatus(profA, patch("/api/graduacoes/" + id + "/status").param("ativa", "false"), 403);
        assertStatus(profA, put("/api/graduacoes/reordenar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"graduacoes\":[{\"id\":" + id + ",\"ordem\":9}]}"), 403);
        assertStatus(profA, delete("/api/graduacoes/" + id), 403);
        assertTrue(graduacaoRepository.findById(graduacaoA.getId()).orElseThrow().getAtiva());
        // Atividade pedagógica autorizada continua: elegibilidade dos alunos.
        assertStatus(profA, get("/api/graduacoes/elegiveis"), 200);
    }

    @Test
    void n16_remocaoNaoApagaGraduacaoComHistoricoEPermiteDesativar() throws Exception {
        // graduacaoA tem inscrições em evento: remover apagaria histórico.
        assertStatus(adminA, delete("/api/graduacoes/" + graduacaoA.getId()), 400);
        assertTrue(graduacaoRepository.findById(graduacaoA.getId()).isPresent(), "Graduação com histórico foi apagada");

        // Sem nenhuma referência, o ADMIN remove.
        Graduacao semUso = new Graduacao();
        semUso.setNome("SemUso-" + sfx);
        semUso.setCorHex("#123456");
        semUso.setOrdem(8);
        semUso.setCheckinsNecessarios(0);
        semUso.setTempoMinimoMeses(0);
        semUso.setValorPadraoGraduacao(BigDecimal.ZERO);
        semUso.setGraduacaoBase(false);
        semUso.setAtiva(true);
        semUso.setAcademia(a1.getAcademia());
        semUso = graduacaoRepository.save(semUso);
        assertStatus(adminA, delete("/api/graduacoes/" + semUso.getId()), 204);
        assertFalse(graduacaoRepository.findById(semUso.getId()).isPresent());

        // T1: graduação real da academia B. O ADMIN de A não alcança; o ADMIN de B (controle positivo) remove.
        Graduacao daB = novaGraduacao(b1.getAcademia(), "DaB-" + sfx, 30, BigDecimal.ZERO);
        assertStatus(adminA, delete("/api/graduacoes/" + daB.getId()), 400);
        assertTrue(graduacaoRepository.findById(daB.getId()).isPresent(), "ADMIN de A apagou graduação da academia B");
        assertStatus(adminB, delete("/api/graduacoes/" + daB.getId()), 204);
        assertFalse(graduacaoRepository.findById(daB.getId()).isPresent());
    }

    // ---------------------------------------------------------------- Revisão técnica 02/12 (A1, A2, A4, A5, A10)

    @Test
    void a1_statusDoEventoSoMudaPelasTransicoesAutorizadas() throws Exception {
        String corpo = "{\"titulo\":\"Evento-A-" + sfx + "\",\"dataEvento\":\"2030-06-01\",\"horaInicio\":\"09:00\","
                + "\"horaFim\":\"12:00\",\"local\":\"Dojo\",\"inicioInscricoes\":\"2030-05-01T00:00:00\","
                + "\"fimInscricoes\":\"2030-05-25T00:00:00\",\"status\":\"%s\"}";
        // PUT não muda status, nem do professor (cancelar é contratual) nem do ADMIN (concluir tem rito próprio).
        chamar(profA, put("/api/eventos-graduacao/" + eventoA.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(corpo, "CANCELADO")));
        assertEquals(StatusEventoGraduacao.RASCUNHO, eventoGraduacaoRepository.findById(eventoA.getId()).orElseThrow().getStatus(),
                "Professor cancelou o evento pelo PUT");
        chamar(adminA, put("/api/eventos-graduacao/" + eventoA.getId()).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(corpo, "CONCLUIDO")));
        assertEquals(StatusEventoGraduacao.RASCUNHO, eventoGraduacaoRepository.findById(eventoA.getId()).orElseThrow().getStatus(),
                "PUT concluiu o evento sem o rito de conclusão");

        // Criação nasce sempre em RASCUNHO (publicar exige itens e passa pela transição).
        MvcResult criado = chamar(profA, post("/api/eventos-graduacao").contentType(MediaType.APPLICATION_JSON)
                .content(String.format(corpo, "PUBLICADO").replace("Evento-A-", "Evento-Novo-")));
        assertEquals(200, criado.getResponse().getStatus(), criado.getResponse().getContentAsString());
        assertTrue(criado.getResponse().getContentAsString().contains("\"status\":\"RASCUNHO\""),
                "Evento criado já publicado: " + criado.getResponse().getContentAsString());

        // O caminho oficial de cancelamento continua exigindo ADMIN.
        assertStatus(profA, patch("/api/eventos-graduacao/" + eventoA.getId() + "/cancelar"), 403);
    }

    @Test
    void a2_agendaEAulasNaoExpoemDadosFinanceirosNemEntidades() throws Exception {
        String personal = "{\"alunoId\":" + a1.getId() + ",\"professorId\":" + professorA.getId()
                + ",\"diaSemana\":\"MONDAY\",\"horaInicial\":\"06:00\",\"horaFinal\":\"06:50\",\"dataInicio\":\"2030-01-01\"}";
        MvcResult agenda = chamar(profA, post("/api/agenda/personais").contentType(MediaType.APPLICATION_JSON).content(personal));
        assertSemDadosSensiveis(agenda, "AlunoA1-" + sfx);
        Long agendaId = agendaPersonalRepository.findAll().stream()
                .filter(a -> a.getAluno().getId().equals(a1.getId())).findFirst().orElseThrow().getId();

        MvcResult aula = chamar(profA, post("/api/aulas/personais/agendas/" + agendaId).param("data", "2030-01-07"));
        assertSemDadosSensiveis(aula, "AlunoA1-" + sfx);
        Long aulaId = aulaPersonalRepository.findAll().stream()
                .filter(a -> a.getAluno().getId().equals(a1.getId())).findFirst().orElseThrow().getId();
        assertSemDadosSensiveis(chamar(profA, patch("/api/aulas/personais/" + aulaId + "/cancelar")
                .contentType(MediaType.APPLICATION_JSON).content("{\"observacao\":\"teste\"}")), "AlunoA1-" + sfx);

        String turma = "{\"professorId\":" + professorA.getId() + ",\"modalidadeId\":" + modalidadeA.getId()
                + ",\"diaSemana\":\"TUESDAY\",\"horaInicial\":\"06:00\",\"horaFinal\":\"06:50\",\"capacidadeMaxima\":10}";
        assertSemDadosSensiveis(chamar(profA, post("/api/agenda/turmas").contentType(MediaType.APPLICATION_JSON).content(turma)),
                "Muay Thai " + sfx);
    }

    @Test
    void a4_professorNaoDescobreVencimentoPorTentativaNemPeloPlano() throws Exception {
        String base = "{\"nome\":\"AlunoA2-" + sfx + "\",\"email\":\"alunoa2-" + sfx + "@teste.local\","
                + "\"tipoAluno\":\"TURMA\",\"ativo\":true,\"modalidadeIds\":[" + modalidadeA.getId() + "]";
        int[] status = new int[2];
        int i = 0;
        for (int dia : new int[]{10, 20}) { // 10 é o vencimento real de A2
            status[i++] = chamar(profA, put("/api/alunos/" + a2.getId()).contentType(MediaType.APPLICATION_JSON)
                    .content(base + ",\"diaVencimento\":" + dia + "}")).getResponse().getStatus();
        }
        assertEquals(status[0], status[1], "Resposta diferente para vencimento certo e errado (oráculo)");
        assertEquals(10, alunoRepository.findById(a2.getId()).orElseThrow().getDiaVencimento());

        Plano comPadrao = new Plano();
        comPadrao.setTipo(TipoPlano.TURMA);
        comPadrao.setQuantidadeAulasSemana(2);
        comPadrao.setValor(new BigDecimal("120.00"));
        comPadrao.setAtivo(true);
        comPadrao.setAcademia(a1.getAcademia());
        comPadrao.setDiaVencimentoPadrao(12);
        planoRepository.save(comPadrao);
        String doProfessor = chamar(profA, get("/api/planos")).getResponse().getContentAsString();
        assertFalse(doProfessor.contains("\"diaVencimentoPadrao\":12"), "Professor vê o vencimento padrão: " + doProfessor);
        assertTrue(chamar(adminA, get("/api/planos")).getResponse().getContentAsString().contains("\"diaVencimentoPadrao\":12"));
    }

    @Test
    void a5_trocarGraduacaoDoItemNaoContornaPrecoDoAdmin() throws Exception {
        Graduacao barata = novaGraduacao(a1.getAcademia(), "Barata-" + sfx, 21, new BigDecimal("50.00"));
        Graduacao cara = novaGraduacao(a1.getAcademia(), "Cara-" + sfx, 22, new BigDecimal("300.00"));
        Graduacao ocupada = novaGraduacao(a1.getAcademia(), "Ocupada-" + sfx, 23, new BigDecimal("80.00"));
        EventoGraduacaoPrajied item = novoItem(eventoA, barata);
        novoItem(eventoA, ocupada);

        assertStatus(profA, put("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds/" + item.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"graduacaoDestinoId\":" + cara.getId() + "}"), 200);
        EventoGraduacaoPrajied depois = prajiedRepository.findById(item.getId()).orElseThrow();
        assertEquals(cara.getId(), depois.getGraduacaoDestino().getId(), "A troca de graduação não foi aplicada");
        assertEquals(0, new BigDecimal("300.00").compareTo(depois.getValor()),
                "Troca de graduação manteve preço que o ADMIN não definiu: " + depois.getValor());
        // Enviar um preço diferente do definido pelo ADMIN continua recusado.
        assertStatus(profA, put("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds/" + item.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"graduacaoDestinoId\":" + barata.getId() + ",\"valor\":300.00}"), 403);

        // Trocar para uma graduação que já tem item no evento: recusado (antes: duplicava).
        assertStatus(profA, put("/api/eventos-graduacao/" + eventoA.getId() + "/prajieds/" + item.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"graduacaoDestinoId\":" + ocupada.getId() + "}"), 400);
    }

    @Test
    void a10_legadosDeAlunoSeguemAMesmaRegraDasDemaisRotasLegadas() throws Exception {
        for (Usuario u : List.of(alunoA1, profA)) {
            assertStatus(u, post("/api/alunos/legado").contentType(MediaType.APPLICATION_JSON).content("{}"), 403);
            assertStatus(u, patch("/api/alunos/" + a1.getId()).contentType(MediaType.APPLICATION_JSON).content("{}"), 403);
        }
        assertStatus(adminA, post("/api/alunos/legado").contentType(MediaType.APPLICATION_JSON).content("{}"), 410);
        assertStatus(adminA, patch("/api/alunos/" + a1.getId()).contentType(MediaType.APPLICATION_JSON).content("{}"), 410);
    }

    private void assertSemDadosSensiveis(MvcResult r, String marcadorEsperado) throws Exception {
        String corpo = r.getResponse().getContentAsString();
        assertEquals(200, r.getResponse().getStatus(), r.getRequest().getRequestURI() + " -> " + corpo);
        assertTrue(corpo.contains(marcadorEsperado), "Resposta sem o dado operacional esperado: " + corpo);
        for (String campo : List.of("valorMensalidade", "diaVencimento", "cpfOuCnpj", "asaasCustomerId", "\"plano\"",
                "\"academia\"", "\"cpf\"")) {
            assertFalse(corpo.contains(campo), r.getRequest().getRequestURI() + " expõe " + campo + ": " + corpo);
        }
    }

    private EventoGraduacaoPrajied novoItem(EventoGraduacao evento, Graduacao graduacao) {
        EventoGraduacaoPrajied item = new EventoGraduacaoPrajied();
        item.setEvento(evento);
        item.setGraduacaoDestino(graduacao);
        item.setValor(graduacao.getValorPadraoGraduacao());
        item.setAtivo(true);
        return prajiedRepository.save(item);
    }

    // ---------------------------------------------------------------- N13: sem status financeiro individual

    @Test
    void n13_professorNaoVeSituacaoFinanceiraDasInscricoes() throws Exception {
        String doProfessor = chamar(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/inscricoes"))
                .getResponse().getContentAsString();
        assertTrue(doProfessor.contains("\"INSCRITO\"") && doProfessor.contains("\"ENCERRADA\""), doProfessor);
        for (String proibido : List.of("PENDENTE_PAGAMENTO", "PAGAMENTO_PROCESSANDO", "\"PAGA\"", "EXPIRADA", "CONFIRMADA")) {
            assertFalse(doProfessor.contains(proibido), "Inscrições expõem " + proibido + ": " + doProfessor);
        }
        assertTrue(doProfessor.contains("\"valor\":50"), "Preço de inscrição continua visível: " + doProfessor);
        assertTrue(chamar(adminA, get("/api/eventos-graduacao/" + eventoA.getId() + "/inscricoes"))
                .getResponse().getContentAsString().contains("PENDENTE_PAGAMENTO"));

        for (String url : List.of("/painel", "/relatorio/participantes", "/relatorio/participantes.csv", "/relatorio")) {
            String corpo = chamar(profA, get("/api/eventos-graduacao/" + eventoA.getId() + url)).getResponse().getContentAsString();
            assertFalse(corpo.contains("PENDENTE_PAGAMENTO") || corpo.contains("EXPIRADA"), url + " expõe status: " + corpo);
        }
        chamarEsperando(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio"), 200)
                .andExpect(jsonPath("$.inscricoesExpiradas").doesNotExist())
                .andExpect(jsonPath("$.inscricoesCanceladas").value(1));

        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio/participantes")
                .param("statusInscricao", "EXPIRADA"), 403);
        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio/participantes")
                .param("statusInscricao", "PAGA"), 403);
        assertStatus(profA, get("/api/eventos-graduacao/" + eventoA.getId() + "/relatorio/participantes")
                .param("statusInscricao", "APROVADA"), 200);
    }

    // ---------------------------------------------------------------- S2: entre academias

    @Test
    void s2_adminNaoAcessaDadosDeOutraAcademia() throws Exception {
        String marcadorB = "AlunoB1-" + sfx;
        // T2: cada caso prova o marcador no acesso autorizado (dono) e o status exato no acesso negado.
        assertIsolado(adminB, adminA, () -> get("/api/alunos/" + b1.getId()), marcadorB, 404);
        assertIsolado(adminB, adminA, () -> get("/api/faturas/aluno/" + b1.getId()), marcadorB, 200);
        assertIsolado(adminB, adminA, () -> get("/api/faturas/" + faturaB1.getId() + "/pagamentos"),
                "\"faturaId\":" + faturaB1.getId(), 400);
        assertIsolado(adminB, adminA, () -> get("/api/eventos-graduacao/" + eventoB.getId()), "Evento-B-" + sfx, 400);
        assertIsolado(adminB, adminA, () -> get("/api/alunos"), marcadorB, 200);
        assertIsolado(adminB, adminA, () -> get("/api/faturas"), marcadorB, 200);
        assertIsolado(profA, profB, () -> get("/api/alunos"), "AlunoA1-" + sfx, 200);
    }

    @Test
    void s2_criacaoDeModalidadeNaoSobrescreveModalidadeDeOutraAcademia() throws Exception {
        Modalidade daAcademiaB = modalidadeRepository.findAll().stream()
                .filter(m -> m.getAcademia().getId().equals(b1.getAcademia().getId()))
                .findFirst().orElseThrow();
        String nomeOriginal = daAcademiaB.getNome();
        String corpo = "{\"id\":" + daAcademiaB.getId()
                + ",\"nome\":\"Sequestrada\",\"ativa\":true,\"tipoModalidade\":\"TURMA\",\"valorMensalidade\":1.0}";

        MvcResult r = chamar(adminA, post("/modalidades").contentType(MediaType.APPLICATION_JSON).content(corpo));
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());

        Modalidade depois = modalidadeRepository.findById(daAcademiaB.getId()).orElseThrow();
        assertEquals(nomeOriginal, depois.getNome(), "Modalidade da academia B foi sobrescrita");
        assertEquals(b1.getAcademia().getId(), depois.getAcademia().getId(), "Modalidade mudou de academia");
    }

    // ---------------------------------------------------------------- S2: exposição de campos

    @Test
    void s2_respostasNaoExpoemCamposSensiveis() throws Exception {
        List<Object[]> chamadas = List.of(
                new Object[]{adminA, get("/api/alunos")},
                new Object[]{adminA, get("/api/alunos/" + a1.getId())},
                new Object[]{adminA, get("/api/faturas")},
                new Object[]{adminA, get("/api/faturas/" + faturaA1.getId() + "/pagamentos")},
                new Object[]{adminA, get("/modalidades")},
                new Object[]{adminA, get("/api/planos")},
                new Object[]{alunoA1, get("/api/alunos/me/faturas")},
                new Object[]{alunoA1, get("/api/faturas/aluno/" + a1.getId())}
        );
        StringBuilder falhas = new StringBuilder();
        for (Object[] c : chamadas) {
            Usuario usuario = (Usuario) c[0];
            MockHttpServletRequestBuilder req = (MockHttpServletRequestBuilder) c[1];
            MvcResult r = chamar(usuario, req);
            String corpo = r.getResponse().getContentAsString();
            String uri = r.getRequest().getRequestURI();
            if (r.getResponse().getStatus() != 200) {
                falhas.append(uri).append(" status ").append(r.getResponse().getStatus()).append('\n');
            }
            for (String campo : CAMPOS_SENSIVEIS) {
                if (corpo.contains("\"" + campo + "\"")) {
                    falhas.append(uri).append(" expõe ").append(campo).append('\n');
                }
            }
        }
        assertEquals("", falhas.toString(), falhas.toString());
    }

    // ---------------------------------------------------------------- Rotas públicas preservadas

    @Test
    void rotaPublicaDeValidacaoDeCertificadoContinuaSemAutenticacao() throws Exception {
        int status = mvc.perform(get("/api/certificados/validar/CODIGO-INEXISTENTE-" + sfx))
                .andReturn().getResponse().getStatus();
        assertNotEquals(401, status);
        assertNotEquals(403, status);
    }

    // ---------------------------------------------------------------- helpers

    private UsernamePasswordAuthenticationToken token(Usuario usuario) {
        return new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name())));
    }

    private MvcResult chamar(Usuario usuario, MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.with(authentication(token(usuario)))).andReturn();
    }

    private org.springframework.test.web.servlet.ResultActions chamarEsperando(
            Usuario usuario, MockHttpServletRequestBuilder req, int status) throws Exception {
        return mvc.perform(req.with(authentication(token(usuario)))).andExpect(status().is(status));
    }

    private void assertStatus(Usuario usuario, MockHttpServletRequestBuilder req, int esperado) throws Exception {
        MvcResult r = chamar(usuario, req);
        assertEquals(esperado, r.getResponse().getStatus(),
                usuario.getEmail() + " " + r.getRequest().getMethod() + " " + r.getRequest().getRequestURI()
                        + " -> " + r.getResponse().getContentAsString());
    }

    /** T2: o dono vê o marcador (prova que o marcador existe); o outro recebe o status esperado e não vê o marcador. */
    private void assertIsolado(Usuario dono, Usuario outro, java.util.function.Supplier<MockHttpServletRequestBuilder> req,
                               String marcador, int statusOutro) throws Exception {
        MvcResult autorizado = chamar(dono, req.get());
        assertTrue(autorizado.getResponse().getStatus() / 100 == 2,
                "Controle positivo falhou: " + autorizado.getResponse().getStatus());
        assertTrue(autorizado.getResponse().getContentAsString().contains(marcador),
                "Marcador ausente na resposta autorizada: " + marcador);
        MvcResult negado = chamar(outro, req.get());
        assertEquals(statusOutro, negado.getResponse().getStatus(),
                outro.getEmail() + " " + negado.getRequest().getRequestURI() + " -> " + negado.getResponse().getContentAsString());
        assertFalse(negado.getResponse().getContentAsString().contains(marcador),
                outro.getEmail() + " recebeu dado de outra academia em " + negado.getRequest().getRequestURI());
    }

    private Graduacao novaGraduacao(Academia academia, String nome, int ordem, BigDecimal preco) {
        Graduacao g = new Graduacao();
        g.setNome(nome);
        g.setCorHex("#123456");
        g.setOrdem(ordem);
        g.setCheckinsNecessarios(0);
        g.setTempoMinimoMeses(0);
        g.setValorPadraoGraduacao(preco);
        g.setGraduacaoBase(false);
        g.setAtiva(true);
        g.setAcademia(academia);
        return graduacaoRepository.save(g);
    }

    private void assertNaoVaza(Usuario usuario, MockHttpServletRequestBuilder req, String marcador) throws Exception {
        MvcResult r = chamar(usuario, req);
        assertFalse(r.getResponse().getContentAsString().contains(marcador),
                usuario.getEmail() + " recebeu dado de outra academia em " + r.getRequest().getRequestURI());
    }

    private void esperar(StringBuilder falhas, Usuario usuario, HttpMethod metodo, String url, int esperado)
            throws Exception {
        MockHttpServletRequestBuilder req = request(metodo, url)
                .contentType(MediaType.APPLICATION_JSON).content("{}");
        int obtido = chamar(usuario, req).getResponse().getStatus();
        if (obtido != esperado) {
            falhas.append(String.format("%s %s %s: esperado %d, obtido %d%n",
                    usuario.getPerfil(), metodo, url, esperado, obtido));
        }
    }

    // ---------------------------------------------------------------- massa de dados sintética

    private Academia academia(String nome) {
        Academia a = new Academia();
        a.setNome("Academia " + nome + " " + sfx);
        a.setCpfOuCnpj("000000000" + nome);
        a.setStatus(StatusAcademia.ATIVA);
        a.setDataCriacao(LocalDateTime.now());
        a.setCodigoCheckInPublico("QR-" + nome + "-" + sfx);
        return academiaRepository.save(a);
    }

    private Plano plano(Academia academia) {
        Plano p = new Plano();
        p.setTipo(TipoPlano.TURMA);
        p.setQuantidadeAulasSemana(3);
        p.setValor(new BigDecimal("150.00"));
        p.setAtivo(true);
        p.setAcademia(academia);
        return planoRepository.save(p);
    }

    private Modalidade modalidade(Academia academia) {
        Modalidade m = new Modalidade();
        m.setNome("Muay Thai " + sfx);
        m.setAtiva(true);
        m.setAcademia(academia);
        m.setTipoModalidade(TipoModalidade.TURMA);
        m.setValorMensalidade(150.0);
        return modalidadeRepository.save(m);
    }

    private Aluno aluno(String nome, Academia academia, Plano plano, Modalidade modalidade) {
        Aluno a = new Aluno();
        a.setNome(nome + "-" + sfx);
        a.setEmail(nome.toLowerCase() + "-" + sfx + "@teste.local");
        a.setFirebaseUid("uid-aluno-" + nome + "-" + sfx);
        a.setAsaasCustomerId("cus_" + nome + "_" + sfx);
        a.setValorMensalidade(new BigDecimal("150.00"));
        a.setDiaVencimento(10);
        a.setTipoAluno(TipoAluno.TURMA);
        a.setAtivo(true);
        a.setAcademia(academia);
        a.setPlano(plano);
        a.setModalidades(new java.util.ArrayList<>(List.of(modalidade)));
        return alunoRepository.save(a);
    }

    private Professor professor(String nome, Academia academia) {
        Professor p = new Professor();
        p.setNome(nome + "-" + sfx);
        p.setAcademia(academia);
        return professorRepository.save(p);
    }

    private Usuario usuario(String nome, PerfilUsuario perfil, Academia academia, Aluno aluno, Professor professor) {
        Usuario u = new Usuario();
        u.setNome(nome);
        u.setEmail(nome + "-" + sfx + "@teste.local");
        u.setFirebaseUid("uid-" + nome + "-" + sfx);
        u.setPerfil(perfil);
        u.setAtivo(true);
        u.setAcademia(academia);
        u.setAluno(aluno);
        u.setProfessor(professor);
        return usuarioRepository.save(u);
    }

    private Fatura fatura(Aluno aluno) {
        Fatura f = new Fatura();
        f.setAluno(aluno);
        f.setAcademia(aluno.getAcademia());
        f.setMesReferencia(LocalDate.of(2030, 1, 1));
        f.setDataVencimento(LocalDate.of(2030, 1, 10));
        f.setValor(new BigDecimal("150.00"));
        f.setStatus(StatusFatura.PENDENTE);
        f.setCriadoEm(LocalDateTime.now());
        f.setAtualizadoEm(LocalDateTime.now());
        return faturaRepository.save(f);
    }

    private void pagamento(Fatura fatura) {
        Pagamento p = new Pagamento();
        p.setFatura(fatura);
        p.setAcademia(fatura.getAcademia());
        p.setValor(fatura.getValor());
        p.setMetodo(MetodoPagamento.DINHEIRO);
        p.setStatus(StatusPagamento.PENDENTE);
        p.setCriadoEm(LocalDateTime.now());
        pagamentoRepository.save(p);
    }

    private void checkIn(Aluno aluno) {
        CheckIn c = new CheckIn();
        c.setAluno(aluno);
        c.setAcademia(aluno.getAcademia());
        c.setDataHora(LocalDateTime.now());
        c.setOrigem(OrigemCheckIn.PROFESSOR);
        c.setAtivo(true);
        checkInRepository.save(c);
    }

    private Notificacao notificacao(Usuario destinatario, Aluno aluno, TipoNotificacao tipo, String titulo) {
        Notificacao n = new Notificacao();
        n.setAcademia(destinatario.getAcademia());
        n.setDestinatario(destinatario);
        n.setAluno(aluno);
        n.setTipoNotificacao(tipo);
        n.setTitulo(titulo);
        n.setMensagem(titulo);
        n.setDataEnvio(LocalDateTime.now());
        n.setCriadaEm(LocalDateTime.now());
        n.setStatus(StatusNotificacao.ENVIADA);
        return notificacaoRepository.save(n);
    }

    private Graduacao graduacao(Academia academia) {
        Graduacao g = new Graduacao();
        g.setNome("Azul-" + sfx);
        g.setCorHex("#0000FF");
        g.setOrdem(5);
        g.setCheckinsNecessarios(10);
        g.setTempoMinimoMeses(3);
        g.setValorPadraoGraduacao(new BigDecimal("50.00"));
        g.setGraduacaoBase(false);
        g.setAtiva(true);
        g.setAcademia(academia);
        return graduacaoRepository.save(g);
    }

    private void inscricao(EventoGraduacao evento, Aluno aluno, Graduacao destino, StatusInscricaoGraduacao status) {
        InscricaoGraduacao i = new InscricaoGraduacao();
        i.setAcademia(evento.getAcademia());
        i.setEvento(evento);
        i.setAluno(aluno);
        i.setGraduacaoDestino(destino);
        i.setValor(new BigDecimal("50.00"));
        i.setStatus(status);
        i.setInscritoEm(LocalDateTime.now());
        if (status == StatusInscricaoGraduacao.EXPIRADA) {
            i.setCanceladoEm(LocalDateTime.now());
            i.setObservacao("Expirada por falta de pagamento");
        }
        inscricaoGraduacaoRepository.save(i);
    }

    private EventoGraduacao evento(Academia academia, Usuario criador) {
        EventoGraduacao e = new EventoGraduacao();
        e.setAcademia(academia);
        e.setTitulo("Evento-" + academia.getNome().charAt(9) + "-" + sfx);
        e.setDataEvento(LocalDate.of(2030, 6, 1));
        e.setHoraInicio(LocalTime.of(9, 0));
        e.setHoraFim(LocalTime.of(12, 0));
        e.setLocal("Dojo");
        e.setInicioInscricoes(LocalDateTime.of(2030, 5, 1, 0, 0));
        e.setFimInscricoes(LocalDateTime.of(2030, 5, 25, 0, 0));
        e.setStatus(StatusEventoGraduacao.RASCUNHO);
        e.setCriadoEm(LocalDateTime.now());
        e.setAtualizadoEm(LocalDateTime.now());
        e.setCriadoPor(criador);
        return eventoGraduacaoRepository.save(e);
    }
}
