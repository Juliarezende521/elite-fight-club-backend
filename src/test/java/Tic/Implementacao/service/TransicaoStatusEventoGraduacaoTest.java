package Tic.Implementacao.service;

import Tic.Implementacao.exception.NegocioException;
import Tic.Implementacao.model.EventoGraduacao;
import Tic.Implementacao.model.StatusEventoGraduacao;
import Tic.Implementacao.security.PermissaoService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Revisão A1: ponto único das transições de status do evento de graduação. */
class TransicaoStatusEventoGraduacaoTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Test
    void cancelarExigeGestaoContratualEProfessorNaoCancela() {
        PermissaoService professor = mock(PermissaoService.class);
        doThrow(new AccessDeniedException("Alteração contratual permitida apenas para ADMIN"))
                .when(professor).exigirGestaoContratual();
        EventoGraduacao evento = evento(StatusEventoGraduacao.PUBLICADO);

        assertThrows(AccessDeniedException.class, () -> TransicaoStatusEventoGraduacao.aplicar(
                professor, evento, StatusEventoGraduacao.CANCELADO, AGORA));
        assertEquals(StatusEventoGraduacao.PUBLICADO, evento.getStatus());
    }

    @Test
    void publicarEConcluirSaoOperacionais() {
        PermissaoService equipe = mock(PermissaoService.class);
        EventoGraduacao evento = evento(StatusEventoGraduacao.RASCUNHO);

        TransicaoStatusEventoGraduacao.aplicar(equipe, evento, StatusEventoGraduacao.PUBLICADO, AGORA);
        assertEquals(StatusEventoGraduacao.PUBLICADO, evento.getStatus());
        assertEquals(AGORA, evento.getAtualizadoEm());
        verify(equipe).exigirAdminOuProfessor();
        verify(equipe, never()).exigirGestaoContratual();

        TransicaoStatusEventoGraduacao.aplicar(equipe, evento, StatusEventoGraduacao.CONCLUIDO, AGORA);
        assertEquals(StatusEventoGraduacao.CONCLUIDO, evento.getStatus());
    }

    @Test
    void statusFinaisNaoVoltamNemDestinoInvalidoEhAceito() {
        PermissaoService admin = mock(PermissaoService.class);
        assertThrows(NegocioException.class, () -> TransicaoStatusEventoGraduacao.aplicar(
                admin, evento(StatusEventoGraduacao.CANCELADO), StatusEventoGraduacao.PUBLICADO, AGORA));
        assertThrows(NegocioException.class, () -> TransicaoStatusEventoGraduacao.aplicar(
                admin, evento(StatusEventoGraduacao.CONCLUIDO), StatusEventoGraduacao.CANCELADO, AGORA));
        assertThrows(NegocioException.class, () -> TransicaoStatusEventoGraduacao.aplicar(
                admin, evento(StatusEventoGraduacao.CANCELADO), StatusEventoGraduacao.CONCLUIDO, AGORA));
        assertThrows(NegocioException.class, () -> TransicaoStatusEventoGraduacao.aplicar(
                admin, evento(StatusEventoGraduacao.PUBLICADO), StatusEventoGraduacao.RASCUNHO, AGORA));
    }

    private EventoGraduacao evento(StatusEventoGraduacao status) {
        EventoGraduacao evento = new EventoGraduacao();
        evento.setStatus(status);
        return evento;
    }
}
