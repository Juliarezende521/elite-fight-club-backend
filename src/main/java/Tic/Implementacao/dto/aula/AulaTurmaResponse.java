package Tic.Implementacao.dto.aula;

import Tic.Implementacao.model.AulaTurma;
import Tic.Implementacao.model.StatusAula;

import java.time.LocalDate;
import java.time.LocalTime;

/** Aula concreta de turma sem entidades aninhadas (revisão A2). */
public record AulaTurmaResponse(Long id, Long horarioTurmaId, Long professorId, String professorNome, Long modalidadeId,
                                String modalidadeNome, LocalDate data, LocalTime horaInicio, LocalTime horaFim,
                                Integer capacidadeMaxima, StatusAula status, String observacao, Long aulaOriginalId) {

    public static AulaTurmaResponse from(AulaTurma a) {
        return new AulaTurmaResponse(a.getId(),
                a.getHorarioTurma() == null ? null : a.getHorarioTurma().getId(),
                a.getProfessor() == null ? null : a.getProfessor().getId(),
                a.getProfessor() == null ? null : a.getProfessor().getNome(),
                a.getModalidade() == null ? null : a.getModalidade().getId(),
                a.getModalidade() == null ? null : a.getModalidade().getNome(),
                a.getData(), a.getHoraInicio(), a.getHoraFim(), a.getCapacidadeMaxima(), a.getStatus(),
                a.getObservacao(), a.getAulaOriginal() == null ? null : a.getAulaOriginal().getId());
    }
}
