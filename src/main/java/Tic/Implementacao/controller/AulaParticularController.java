package Tic.Implementacao.controller;

import Tic.Implementacao.exception.ApiErrorResponse;
import Tic.Implementacao.security.PermissaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rota legada desativada no card S1 (sem isolamento por academia e sem controle de perfil).
 * Entidade, repositório e service foram preservados; só a exposição HTTP foi encerrada.
 */
@RestController
@RequestMapping("/aulas_particulares")
@Deprecated
public class AulaParticularController {

    private final PermissaoService permissaoService;

    public AulaParticularController(PermissaoService permissaoService) {
        this.permissaoService = permissaoService;
    }

    @RequestMapping(value = {"", "/**"}, method = {
            RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE
    })
    public ResponseEntity<ApiErrorResponse> endpointLegadoDesativado() {
        return EndpointLegadoDesativado.responder(permissaoService,
                "Endpoint legado /aulas_particulares desativado. Use /api/agenda/personais e /api/aulas/personais.");
    }
}
