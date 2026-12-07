package Tic.Implementacao.controller;

import Tic.Implementacao.dto.plano.PlanoResponse;
import Tic.Implementacao.dto.agenda.PlanoRequest;
import Tic.Implementacao.model.Plano;
import Tic.Implementacao.service.PlanoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/planos")
public class PlanoController {

    private final PlanoService service;

    public PlanoController(PlanoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<PlanoResponse>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos().stream().map(service::paraResposta).toList());
    }

    @PostMapping
    public ResponseEntity<PlanoResponse> salvar(@Valid @RequestBody PlanoRequest request) {
        return ResponseEntity.ok(PlanoResponse.from(service.salvar(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PlanoResponse> atualizar(@PathVariable Long id, @Valid @RequestBody PlanoRequest request) {
        return ResponseEntity.ok(PlanoResponse.from(service.atualizar(id, request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<PlanoResponse> alterarStatus(@PathVariable Long id, @RequestParam boolean ativo) {
        return ResponseEntity.ok(PlanoResponse.from(service.alterarStatus(id, ativo)));
    }
}
