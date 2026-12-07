package Tic.Implementacao.controller;

import Tic.Implementacao.exception.ApiErrorResponse;
import Tic.Implementacao.security.PermissaoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/**
 * Resposta padrão para rotas legadas desativadas (mesmo contrato de /financeiros).
 *
 * ADMIN recebe 410 GONE com o substituto oficial; os demais perfis recebem 403
 * (AccessDeniedException), para não revelar detalhes de rotas internas.
 */
final class EndpointLegadoDesativado {

    static final String CODIGO = "LEGACY_ENDPOINT_DISABLED";

    private EndpointLegadoDesativado() {
    }

    static ResponseEntity<ApiErrorResponse> responder(PermissaoService permissaoService, String mensagem) {
        permissaoService.exigirAdmin();
        return ResponseEntity.status(HttpStatus.GONE)
                .body(new ApiErrorResponse(410, CODIGO, mensagem, Map.of()));
    }
}
