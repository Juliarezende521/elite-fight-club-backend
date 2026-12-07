package Tic.Implementacao.controller;

import Tic.Implementacao.dto.checkin.RegistrarCheckInRequest;
import Tic.Implementacao.dto.presenca.CheckInResponse;
import Tic.Implementacao.exception.ApiErrorResponse;
import Tic.Implementacao.model.CheckIn;
import Tic.Implementacao.security.PermissaoService;
import Tic.Implementacao.service.CheckInService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Check-in manual (ADMIN/PROFESSOR). As rotas CRUD legadas foram desativadas no card S1:
 * listavam e alteravam check-ins de todas as academias.
 * Substitutos: GET /api/alunos/me/check-ins, GET /api/alunos/{alunoId}/check-ins e fluxo QR.
 */
@RestController
@RequestMapping("/api/checkins")
public class CheckInController {

    private final CheckInService service;
    private final PermissaoService permissaoService;

    public CheckInController(CheckInService service, PermissaoService permissaoService) {
        this.service = service;
        this.permissaoService = permissaoService;
    }

    @PostMapping("/registrar")
    public ResponseEntity<CheckInResponse> registrarCheckIn(@Valid @RequestBody RegistrarCheckInRequest request) {
        return ResponseEntity.ok(paraResposta(service.registrarCheckIn(request)));
    }

    @RequestMapping(value = {"", "/**"}, method = {
            RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE
    })
    @Deprecated
    public ResponseEntity<ApiErrorResponse> endpointLegadoDesativado() {
        return EndpointLegadoDesativado.responder(permissaoService,
                "Endpoint legado de check-ins desativado. Use POST /api/checkins/registrar, "
                        + "GET /api/alunos/me/check-ins, GET /api/alunos/{alunoId}/check-ins ou o check-in por QR Code.");
    }

    private CheckInResponse paraResposta(CheckIn checkIn) {
        return new CheckInResponse(
                checkIn.getId(),
                checkIn.getAluno() == null ? null : checkIn.getAluno().getId(),
                checkIn.getAluno() == null ? null : checkIn.getAluno().getNome(),
                checkIn.getAulaTurma() == null ? null : checkIn.getAulaTurma().getId(),
                checkIn.getAulaPersonal() == null ? null : checkIn.getAulaPersonal().getId(),
                checkIn.getDataHora(),
                checkIn.getOrigem(),
                checkIn.getConfirmadoPor() == null ? null : checkIn.getConfirmadoPor().getNome()
        );
    }
}
