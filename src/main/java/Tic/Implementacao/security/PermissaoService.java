package Tic.Implementacao.security;

import Tic.Implementacao.model.PerfilUsuario;
import Tic.Implementacao.model.Usuario;
import Tic.Implementacao.model.Academia;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class PermissaoService {

    public Usuario usuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Usuario usuario)) {
            throw new RuntimeException("Usuário não autenticado");
        }
        return usuario;
    }

    public void exigirAdminOuProfessor() {
        Usuario usuario = usuarioAtual();
        if (usuario.getPerfil() != PerfilUsuario.ADMIN && usuario.getPerfil() != PerfilUsuario.PROFESSOR) {
            throw new AccessDeniedException("Acesso permitido apenas para ADMIN ou PROFESSOR");
        }
    }

    public Academia academiaAtual() {
        Usuario usuario = usuarioAtual();
        if (usuario.getAcademia() == null) {
            throw new RuntimeException("Usuário autenticado não possui academia vinculada");
        }
        return usuario.getAcademia();
    }

    public Long academiaAtualId() {
        return academiaAtual().getId();
    }

    public void exigirAdmin() {
        Usuario usuario = usuarioAtual();
        if (usuario.getPerfil() != PerfilUsuario.ADMIN) {
            throw new AccessDeniedException("Acesso permitido apenas para ADMIN");
        }
    }

    /**
     * Financeiro administrativo da academia (DN5): somente ADMIN.
     * Ponto único para a futura concessão de permissões financeiras a funcionários.
     */
    public boolean temAcessoFinanceiro() {
        return usuarioAtual().getPerfil() == PerfilUsuario.ADMIN;
    }

    public void exigirAcessoFinanceiro() {
        if (!temAcessoFinanceiro()) {
            throw new AccessDeniedException("Acesso ao financeiro permitido apenas para ADMIN");
        }
    }

    /**
     * Gestão contratual (regra geral): inativar/reativar aluno, alterar modalidades contratadas e tipo de aluno,
     * cancelar evento com inscrições. Hoje somente ADMIN; ponto único para permissões por funcionário (MVP 2).
     */
    public boolean temGestaoContratual() {
        return usuarioAtual().getPerfil() == PerfilUsuario.ADMIN;
    }

    public void exigirGestaoContratual() {
        if (!temGestaoContratual()) {
            throw new AccessDeniedException("Alteração contratual permitida apenas para ADMIN");
        }
    }

    /**
     * Configuração da academia (N16): estrutura de graduações (níveis, cores, ordem, critérios, ativação,
     * remoção). Hoje somente ADMIN; ponto único para permissões por funcionário (MVP 2).
     */
    public void exigirConfiguracaoAcademia() {
        if (usuarioAtual().getPerfil() != PerfilUsuario.ADMIN) {
            throw new AccessDeniedException("Configuração da academia permitida apenas para ADMIN");
        }
    }

    /** Id do aluno vinculado ao usuário autenticado; falha para quem não é ALUNO com cadastro. */
    public Long alunoAtualId() {
        Usuario usuario = usuarioAtual();
        if (usuario.getPerfil() != PerfilUsuario.ALUNO || usuario.getAluno() == null) {
            throw new AccessDeniedException("Acesso permitido apenas para aluno com cadastro vinculado");
        }
        return usuario.getAluno().getId();
    }

    /** true quando o usuário autenticado é o próprio aluno informado. */
    public boolean ehProprioAluno(Long alunoId) {
        Usuario usuario = usuarioAtual();
        return usuario.getPerfil() == PerfilUsuario.ALUNO
                && usuario.getAluno() != null
                && alunoId != null
                && alunoId.equals(usuario.getAluno().getId());
    }

    /** ADMIN ou PROFESSOR; ALUNO somente sobre o próprio cadastro. */
    public void exigirStaffOuProprioAluno(Long alunoId) {
        Usuario usuario = usuarioAtual();
        if (usuario.getPerfil() == PerfilUsuario.ADMIN || usuario.getPerfil() == PerfilUsuario.PROFESSOR) {
            return;
        }
        if (!ehProprioAluno(alunoId)) {
            throw new AccessDeniedException("Aluno pode acessar apenas os próprios dados");
        }
    }

    /** Financeiro (ADMIN); ALUNO somente sobre os próprios dados financeiros. */
    public void exigirAcessoFinanceiroOuProprioAluno(Long alunoId) {
        if (temAcessoFinanceiro()) {
            return;
        }
        if (!ehProprioAluno(alunoId)) {
            throw new AccessDeniedException("Acesso financeiro permitido apenas para ADMIN ou para o próprio aluno");
        }
    }

    public void exigirPermissao(PermissaoSistema permissao) {
        if (!temPermissao(permissao)) {
            throw new AccessDeniedException("Usuário sem permissão: " + permissao.name());
        }
    }

    public boolean temPermissao(PermissaoSistema permissao) {
        Usuario usuario = usuarioAtual();
        if (permissao == PermissaoSistema.PAGAMENTO_CONFIRMAR) {
            return usuario.getPerfil() == PerfilUsuario.ADMIN;
        }
        return false;
    }
}
