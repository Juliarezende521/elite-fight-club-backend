package Tic.Implementacao.controller;

import Tic.Implementacao.dto.financeiro.FaturaResponse;
import Tic.Implementacao.service.FaturaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/faturas")
public class FaturaController {

    private final FaturaService service;

    public FaturaController(FaturaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<FaturaResponse>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas().stream().map(FaturaResponse::from).toList());
    }

    /** ADMIN ou o próprio aluno. O front do aluno deve preferir GET /api/alunos/me/faturas. */
    @GetMapping("/aluno/{alunoId}")
    public ResponseEntity<List<FaturaResponse>> listarPorAluno(@PathVariable Long alunoId) {
        return ResponseEntity.ok(service.listarPorAluno(alunoId).stream().map(FaturaResponse::from).toList());
    }

    @PostMapping("/aluno/{alunoId}/mensal/{mesReferencia}")
    public ResponseEntity<FaturaResponse> gerarFaturaMensal(@PathVariable Long alunoId, @PathVariable String mesReferencia) {
        return ResponseEntity.ok(FaturaResponse.from(
                service.gerarFaturaMensalManual(alunoId, YearMonth.parse(mesReferencia))));
    }

    @PostMapping("/mensais/{mesReferencia}")
    public ResponseEntity<Void> gerarFaturasMensais(@PathVariable String mesReferencia) {
        service.gerarFaturasMensais(YearMonth.parse(mesReferencia));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<FaturaResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(FaturaResponse.from(service.cancelar(id)));
    }
}
