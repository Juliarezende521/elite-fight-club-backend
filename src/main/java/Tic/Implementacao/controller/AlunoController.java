package Tic.Implementacao.controller;


import Tic.Implementacao.dto.aluno.AlunoResponse;
import Tic.Implementacao.dto.aluno.CriarAlunoRequest;
import Tic.Implementacao.dto.financeiro.FaturaResponse;
import Tic.Implementacao.dto.aluno.AtualizarAlunoRequest;
import Tic.Implementacao.dto.aluno.AtualizarModalidadesAlunoRequest;
import Tic.Implementacao.exception.ApiErrorResponse;
import Tic.Implementacao.dto.graduacao.AlterarGraduacaoAlunoRequest;
import Tic.Implementacao.dto.graduacao.HistoricoGraduacaoResponse;
import Tic.Implementacao.dto.graduacao.PromoverGraduacaoAlunoRequest;
import Tic.Implementacao.dto.graduacao.avaliacao.AvaliacaoGraduacaoResponse;
import Tic.Implementacao.dto.graduacao.certificado.CertificadoGraduacaoResponse;
import Tic.Implementacao.dto.graduacao.certificado.GraduacaoAlunoResumoResponse;
import Tic.Implementacao.dto.graduacao.certificado.HistoricoGraduacaoCompletoResponse;
import Tic.Implementacao.dto.graduacao.convite.ConviteGraduacaoResponse;
import Tic.Implementacao.dto.graduacao.evento.EventoGraduacaoAlunoResponse;
import Tic.Implementacao.dto.graduacao.inscricao.InscricaoGraduacaoResponse;
import Tic.Implementacao.dto.graduacao.inscricao.CriarPixInscricaoGraduacaoResponse;
import Tic.Implementacao.dto.notificacao.NotificacaoResponse;
import Tic.Implementacao.model.Aluno;
import Tic.Implementacao.security.PermissaoService;
import Tic.Implementacao.service.AlunoService;
import Tic.Implementacao.service.AvaliacaoGraduacaoService;
import Tic.Implementacao.service.CertificadoGraduacaoService;
import Tic.Implementacao.service.EventoGraduacaoService;
import Tic.Implementacao.service.FaturaService;
import Tic.Implementacao.service.GraduacaoAlunoService;
import Tic.Implementacao.service.NotificacaoService;
import Tic.Implementacao.service.PagamentoService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/alunos")
public class AlunoController {

    private AlunoService service;
    private final GraduacaoAlunoService graduacaoAlunoService;
    private final EventoGraduacaoService eventoGraduacaoService;
    private final PagamentoService pagamentoService;
    private final AvaliacaoGraduacaoService avaliacaoGraduacaoService;
    private final NotificacaoService notificacaoService;
    private final CertificadoGraduacaoService certificadoGraduacaoService;
    private final FaturaService faturaService;
    private final PermissaoService permissaoService;

    public AlunoController(AlunoService service, GraduacaoAlunoService graduacaoAlunoService,
                           EventoGraduacaoService eventoGraduacaoService,
                           PagamentoService pagamentoService,
                           AvaliacaoGraduacaoService avaliacaoGraduacaoService,
                           NotificacaoService notificacaoService,
                           CertificadoGraduacaoService certificadoGraduacaoService,
                           FaturaService faturaService,
                           PermissaoService permissaoService){
        this.service = service;
        this.graduacaoAlunoService = graduacaoAlunoService;
        this.eventoGraduacaoService = eventoGraduacaoService;
        this.pagamentoService = pagamentoService;
        this.avaliacaoGraduacaoService = avaliacaoGraduacaoService;
        this.notificacaoService = notificacaoService;
        this.certificadoGraduacaoService = certificadoGraduacaoService;
        this.faturaService = faturaService;
        this.permissaoService = permissaoService;
    }

    //GET
    @GetMapping
    public ResponseEntity<List<AlunoResponse>> listar(){
        return ResponseEntity.ok(service.listar().stream().map(service::paraResposta).toList());
    }

    //GET ID

    @GetMapping("/{id}")
    public ResponseEntity<AlunoResponse> exibirIdentificacao(@PathVariable Long id){
        Optional<Aluno> alu = service.exibirIdentificacao(id);
        if(alu.isEmpty()){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(service.paraResposta(alu.get()));
    }

    @GetMapping("/modalidade/{modalidadeId}")
    public ResponseEntity<List<AlunoResponse>> listarPorModalidade(@PathVariable Long modalidadeId) {
        return ResponseEntity.ok(service.listarPorModalidade(modalidadeId).stream().map(service::paraResposta).toList());
    }

    @GetMapping("/tipo-modalidade/{tipoModalidade}")
    public ResponseEntity<List<AlunoResponse>> listarPorTipoModalidade(@PathVariable String tipoModalidade) {
        return ResponseEntity.ok(service.listarPorTipoModalidade(tipoModalidade).stream().map(service::paraResposta).toList());
    }

    @PostMapping
    public ResponseEntity<AlunoResponse> criarAluno(@Valid @RequestBody CriarAlunoRequest request){
        return ResponseEntity.ok(service.paraResposta(service.criarAluno(request)));
    }

    @PostMapping("/legado")
    public ResponseEntity<ApiErrorResponse> salva(@RequestBody(required = false) Map<String, Object> ignored){
        return endpointLegadoDesativado();
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id){
        if(service.remove(id)){
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiErrorResponse> atualizarDados(@PathVariable Long id,
                                                           @RequestBody(required = false) Map<String, Object> ignored){
        return endpointLegadoDesativado();
    }

    @PutMapping("/{id}")
    public ResponseEntity<AlunoResponse> atualizarCadastro(@PathVariable Long id,
                                                   @Valid @RequestBody AtualizarAlunoRequest request) {
        return ResponseEntity.ok(service.paraResposta(service.atualizarCadastro(id, request)));
    }

    @PutMapping("/{id}/modalidades")
    public ResponseEntity<AlunoResponse> atualizarModalidades(@PathVariable Long id,
                                                       @Valid @RequestBody AtualizarModalidadesAlunoRequest request) {
        return ResponseEntity.ok(service.paraResposta(service.atualizarModalidades(id, request.getModalidadeIds())));
    }

    @PostMapping("/{alunoId}/graduacao")
    public ResponseEntity<HistoricoGraduacaoResponse> alterarGraduacao(@PathVariable Long alunoId,
                                                                        @Valid @RequestBody AlterarGraduacaoAlunoRequest request) {
        return ResponseEntity.ok(graduacaoAlunoService.alterarGraduacao(alunoId, request));
    }

    @PostMapping("/{alunoId}/graduacao/promover")
    public ResponseEntity<HistoricoGraduacaoResponse> promoverGraduacao(@PathVariable Long alunoId,
                                                                         @Valid @RequestBody PromoverGraduacaoAlunoRequest request) {
        return ResponseEntity.ok(graduacaoAlunoService.promoverParaProximaGraduacao(alunoId, request));
    }

    @GetMapping("/{alunoId}/graduacoes/historico")
    public ResponseEntity<List<HistoricoGraduacaoResponse>> historicoGraduacoes(@PathVariable Long alunoId) {
        return ResponseEntity.ok(graduacaoAlunoService.listarHistoricoAluno(alunoId));
    }

    @GetMapping("/{alunoId}/graduacoes/historico-completo")
    public ResponseEntity<List<HistoricoGraduacaoCompletoResponse>> historicoCompleto(@PathVariable Long alunoId) {
        return ResponseEntity.ok(certificadoGraduacaoService.historicoCompletoAluno(alunoId));
    }

    @GetMapping(value = "/{alunoId}/graduacoes/historico-completo.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<byte[]> historicoCompletoCsv(@PathVariable Long alunoId) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("historico-graduacao-aluno-" + alunoId + ".csv", StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(certificadoGraduacaoService.exportarHistoricoCompletoCsv(alunoId));
    }

    @GetMapping("/me/graduacoes/historico")
    public ResponseEntity<List<HistoricoGraduacaoResponse>> meuHistoricoGraduacoes() {
        return ResponseEntity.ok(graduacaoAlunoService.listarHistoricoAlunoAtual());
    }

    /** Faturas do aluno autenticado. Substitui GET /api/faturas/aluno/{alunoId} no front do aluno. */
    @GetMapping("/me/faturas")
    public ResponseEntity<List<FaturaResponse>> minhasFaturas() {
        return ResponseEntity.ok(faturaService.listarDoAlunoAtual().stream().map(FaturaResponse::from).toList());
    }

    @GetMapping("/me/graduacoes")
    public ResponseEntity<GraduacaoAlunoResumoResponse> minhasGraduacoes() {
        return ResponseEntity.ok(certificadoGraduacaoService.graduacoesDoAlunoAtual());
    }

    @GetMapping("/me/certificados")
    public ResponseEntity<List<CertificadoGraduacaoResponse>> meusCertificados() {
        return ResponseEntity.ok(certificadoGraduacaoService.listarCertificadosDoAlunoAtual());
    }

    @GetMapping("/me/eventos-graduacao")
    public ResponseEntity<List<EventoGraduacaoAlunoResponse>> meusEventosGraduacao() {
        return ResponseEntity.ok(eventoGraduacaoService.listarEventosDoAlunoAtual());
    }

    @GetMapping("/me/eventos-graduacao/{eventoId}")
    public ResponseEntity<EventoGraduacaoAlunoResponse> meuEventoGraduacao(@PathVariable Long eventoId) {
        return ResponseEntity.ok(eventoGraduacaoService.buscarEventoDoAlunoAtual(eventoId));
    }

    @GetMapping("/me/convites-graduacao")
    public ResponseEntity<List<ConviteGraduacaoResponse>> meusConvitesGraduacao() {
        return ResponseEntity.ok(eventoGraduacaoService.listarConvitesDoAlunoAtual());
    }

    @PostMapping("/me/convites-graduacao/{conviteId}/aceitar")
    public ResponseEntity<ConviteGraduacaoResponse> aceitarConviteGraduacao(@PathVariable Long conviteId) {
        return ResponseEntity.ok(eventoGraduacaoService.aceitarConvite(conviteId));
    }

    @PostMapping("/me/convites-graduacao/{conviteId}/recusar")
    public ResponseEntity<ConviteGraduacaoResponse> recusarConviteGraduacao(@PathVariable Long conviteId) {
        return ResponseEntity.ok(eventoGraduacaoService.recusarConvite(conviteId));
    }

    @GetMapping("/me/inscricoes-graduacao")
    public ResponseEntity<List<InscricaoGraduacaoResponse>> minhasInscricoesGraduacao() {
        return ResponseEntity.ok(eventoGraduacaoService.listarInscricoesDoAlunoAtual());
    }

    @PostMapping("/me/eventos-graduacao/{eventoId}/inscrever")
    public ResponseEntity<InscricaoGraduacaoResponse> inscreverEventoGraduacao(@PathVariable Long eventoId) {
        return ResponseEntity.ok(eventoGraduacaoService.inscreverAlunoAtual(eventoId));
    }

    @PostMapping("/me/inscricoes-graduacao/{inscricaoId}/pix")
    public ResponseEntity<CriarPixInscricaoGraduacaoResponse> criarPixInscricaoGraduacao(@PathVariable Long inscricaoId) {
        return ResponseEntity.ok(pagamentoService.criarPixInscricaoGraduacao(inscricaoId));
    }

    @PatchMapping("/me/inscricoes-graduacao/{inscricaoId}/cancelar")
    public ResponseEntity<InscricaoGraduacaoResponse> cancelarInscricaoGraduacao(@PathVariable Long inscricaoId) {
        return ResponseEntity.ok(eventoGraduacaoService.cancelarInscricaoAlunoAtual(inscricaoId));
    }

    @GetMapping("/me/avaliacoes-graduacao")
    public ResponseEntity<List<AvaliacaoGraduacaoResponse>> minhasAvaliacoesGraduacao() {
        return ResponseEntity.ok(avaliacaoGraduacaoService.listarAvaliacoesAlunoAtual());
    }

    @GetMapping("/me/avaliacoes-graduacao/{avaliacaoId}")
    public ResponseEntity<AvaliacaoGraduacaoResponse> minhaAvaliacaoGraduacao(@PathVariable Long avaliacaoId) {
        return ResponseEntity.ok(avaliacaoGraduacaoService.buscarAvaliacaoAlunoAtual(avaliacaoId));
    }

    @GetMapping("/me/notificacoes")
    public ResponseEntity<List<NotificacaoResponse>> minhasNotificacoes(
            @RequestParam(defaultValue = "false") boolean somenteNaoLidas) {
        return ResponseEntity.ok(notificacaoService.listarDoUsuarioAtual(somenteNaoLidas));
    }

    @PatchMapping("/me/notificacoes/{id}/lida")
    public ResponseEntity<NotificacaoResponse> marcarNotificacaoComoLida(@PathVariable Long id) {
        return ResponseEntity.ok(notificacaoService.marcarComoLida(id));
    }

    @PatchMapping("/me/notificacoes/marcar-todas-lidas")
    public ResponseEntity<Void> marcarTodasNotificacoesComoLidas() {
        notificacaoService.marcarTodasComoLidas();
        return ResponseEntity.noContent().build();
    }

    // A10: mesmo contrato das demais rotas legadas (410 para ADMIN, 403 para os outros perfis).
    private ResponseEntity<ApiErrorResponse> endpointLegadoDesativado() {
        return EndpointLegadoDesativado.responder(permissaoService,
                "Endpoint legado de alunos desativado. Use POST /api/alunos ou PUT /api/alunos/{id}.");
    }

}
