package Tic.Implementacao.security;

import Tic.Implementacao.model.Aluno;
import Tic.Implementacao.model.PerfilUsuario;
import Tic.Implementacao.model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Regras centrais do card S2 e da decisão DN5, por perfil. */
class PermissaoServiceTest {

    private final PermissaoService service = new PermissaoService();

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acessoFinanceiroEhExclusivoDoAdmin() {
        autenticar(PerfilUsuario.ADMIN, null);
        assertTrue(service.temAcessoFinanceiro());
        assertDoesNotThrow(service::exigirAcessoFinanceiro);

        autenticar(PerfilUsuario.PROFESSOR, null);
        assertFalse(service.temAcessoFinanceiro());
        assertThrows(AccessDeniedException.class, service::exigirAcessoFinanceiro);

        autenticar(PerfilUsuario.ALUNO, 10L);
        assertFalse(service.temAcessoFinanceiro());
        assertThrows(AccessDeniedException.class, service::exigirAcessoFinanceiro);
    }

    @Test
    void alunoAcessaSomenteOsPropriosDadosFinanceiros() {
        autenticar(PerfilUsuario.ALUNO, 10L);
        assertDoesNotThrow(() -> service.exigirAcessoFinanceiroOuProprioAluno(10L));
        assertThrows(AccessDeniedException.class, () -> service.exigirAcessoFinanceiroOuProprioAluno(11L));
        assertThrows(AccessDeniedException.class, () -> service.exigirAcessoFinanceiroOuProprioAluno(null));
    }

    @Test
    void professorNaoAcessaFinanceiroDeAlunoNenhum() {
        autenticar(PerfilUsuario.PROFESSOR, null);
        assertThrows(AccessDeniedException.class, () -> service.exigirAcessoFinanceiroOuProprioAluno(10L));
    }

    @Test
    void equipeAcessaCadastroDeQualquerAlunoEAlunoSomenteOProprio() {
        autenticar(PerfilUsuario.ADMIN, null);
        assertDoesNotThrow(() -> service.exigirStaffOuProprioAluno(10L));
        autenticar(PerfilUsuario.PROFESSOR, null);
        assertDoesNotThrow(() -> service.exigirStaffOuProprioAluno(10L));
        autenticar(PerfilUsuario.ALUNO, 10L);
        assertDoesNotThrow(() -> service.exigirStaffOuProprioAluno(10L));
        assertThrows(AccessDeniedException.class, () -> service.exigirStaffOuProprioAluno(11L));
    }

    @Test
    void alunoAtualIdExigeAlunoComCadastroVinculado() {
        autenticar(PerfilUsuario.ALUNO, 10L);
        assertEquals(10L, service.alunoAtualId());

        autenticar(PerfilUsuario.ALUNO, null);
        assertThrows(AccessDeniedException.class, service::alunoAtualId);

        autenticar(PerfilUsuario.ADMIN, null);
        assertThrows(AccessDeniedException.class, service::alunoAtualId);
    }

    private void autenticar(PerfilUsuario perfil, Long alunoId) {
        Usuario usuario = new Usuario();
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);
        if (alunoId != null) {
            Aluno aluno = new Aluno();
            aluno.setId(alunoId);
            usuario.setAluno(aluno);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }
}
