package Tic.Implementacao.controller;

import Tic.Implementacao.dto.agenda.AgendaPersonalResponse;
import Tic.Implementacao.dto.agenda.HorarioTurmaResponse;
import Tic.Implementacao.dto.agenda.AgendaPersonalRequest;
import Tic.Implementacao.dto.agenda.HorarioTurmaRequest;
import Tic.Implementacao.dto.agenda.ItemAgendaProfessorResponse;
import Tic.Implementacao.service.AgendaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/agenda")
public class AgendaController {

    private final AgendaService service;

    public AgendaController(AgendaService service) {
        this.service = service;
    }

    @PostMapping("/turmas")
    public ResponseEntity<HorarioTurmaResponse> cadastrarHorarioTurma(@Valid @RequestBody HorarioTurmaRequest request) {
        return ResponseEntity.ok(HorarioTurmaResponse.from(service.cadastrarHorarioTurma(request)));
    }

    @PutMapping("/turmas/{id}")
    public ResponseEntity<HorarioTurmaResponse> atualizarHorarioTurma(@PathVariable Long id, @Valid @RequestBody HorarioTurmaRequest request) {
        return ResponseEntity.ok(HorarioTurmaResponse.from(service.atualizarHorarioTurma(id, request)));
    }

    @PatchMapping("/turmas/{id}/status")
    public ResponseEntity<HorarioTurmaResponse> alterarStatusHorarioTurma(@PathVariable Long id, @RequestParam boolean ativo) {
        return ResponseEntity.ok(HorarioTurmaResponse.from(service.alterarStatusHorarioTurma(id, ativo)));
    }

    @PostMapping("/personais")
    public ResponseEntity<AgendaPersonalResponse> cadastrarAgendaPersonal(@Valid @RequestBody AgendaPersonalRequest request) {
        return ResponseEntity.ok(AgendaPersonalResponse.from(service.cadastrarAgendaPersonal(request)));
    }

    @PutMapping("/personais/{id}")
    public ResponseEntity<AgendaPersonalResponse> atualizarAgendaPersonal(@PathVariable Long id, @Valid @RequestBody AgendaPersonalRequest request) {
        return ResponseEntity.ok(AgendaPersonalResponse.from(service.atualizarAgendaPersonal(id, request)));
    }

    @PatchMapping("/personais/{id}/status")
    public ResponseEntity<AgendaPersonalResponse> alterarStatusAgendaPersonal(@PathVariable Long id, @RequestParam boolean ativo) {
        return ResponseEntity.ok(AgendaPersonalResponse.from(service.alterarStatusAgendaPersonal(id, ativo)));
    }

    @GetMapping("/professores/{professorId}")
    public ResponseEntity<List<ItemAgendaProfessorResponse>> listarAgendaProfessor(
            @PathVariable Long professorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return ResponseEntity.ok(service.listarAgendaProfessorPorData(professorId, data));
    }
}
