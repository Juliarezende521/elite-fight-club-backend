package Tic.Implementacao.dto.aluno;

import Tic.Implementacao.dto.modalidade.ModalidadeResponse;
import Tic.Implementacao.dto.plano.PlanoResponse;
import Tic.Implementacao.model.Aluno;
import Tic.Implementacao.model.Graduacao;
import Tic.Implementacao.model.TipoAluno;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contrato de aluno para a API. Não expõe firebaseUid, asaasCustomerId nem a Academia.
 * valorMensalidade e diaVencimento vêm null quando quem consulta não tem acesso financeiro (DN5).
 */
public record AlunoResponse(
        Long id,
        String nome,
        String cpf,
        int idade,
        float peso,
        float altura,
        String email,
        TipoAluno tipoAluno,
        BigDecimal valorMensalidade,
        Integer diaVencimento,
        Integer quantidadeCheckins,
        Boolean ativo,
        String graduacao,
        GraduacaoResumo graduacaoAtual,
        PlanoResponse plano,
        List<ModalidadeResponse> modalidades
) {

    public record GraduacaoResumo(Long id, String nome, String corHex, Integer ordem) {
        static GraduacaoResumo from(Graduacao graduacao) {
            return graduacao == null ? null
                    : new GraduacaoResumo(graduacao.getId(), graduacao.getNome(), graduacao.getCorHex(), graduacao.getOrdem());
        }
    }

    public static AlunoResponse from(Aluno aluno, boolean incluirFinanceiro) {
        List<ModalidadeResponse> modalidades = aluno.getModalidades() == null ? List.of()
                : aluno.getModalidades().stream().map(ModalidadeResponse::from).toList();
        return new AlunoResponse(
                aluno.getId(),
                aluno.getNome(),
                aluno.getCpf(),
                aluno.getIdade(),
                aluno.getPeso(),
                aluno.getAltura(),
                aluno.getEmail(),
                aluno.getTipoAluno(),
                incluirFinanceiro ? aluno.getValorMensalidade() : null,
                incluirFinanceiro ? aluno.getDiaVencimento() : null,
                aluno.getQuantidadeCheckins(),
                aluno.getAtivo(),
                aluno.getGraduacao(),
                GraduacaoResumo.from(aluno.getGraduacaoAtual()),
                PlanoResponse.from(aluno.getPlano(), incluirFinanceiro),
                modalidades
        );
    }
}
