package Tic.Implementacao.dto.agenda;

import Tic.Implementacao.model.HorarioTurma;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Horário recorrente de turma sem entidades aninhadas (revisão A2). */
public record HorarioTurmaResponse(Long id, Long professorId, String professorNome, Long modalidadeId,
                                   String modalidadeNome, DayOfWeek diaSemana, LocalTime horaInicial,
                                   LocalTime horaFinal, Integer capacidadeMaxima, Boolean ativo) {

    public static HorarioTurmaResponse from(HorarioTurma h) {
        return new HorarioTurmaResponse(h.getId(),
                h.getProfessor() == null ? null : h.getProfessor().getId(),
                h.getProfessor() == null ? null : h.getProfessor().getNome(),
                h.getModalidade() == null ? null : h.getModalidade().getId(),
                h.getModalidade() == null ? null : h.getModalidade().getNome(),
                h.getDiaSemana(), h.getHoraInicial(), h.getHoraFinal(), h.getCapacidadeMaxima(), h.getAtivo());
    }
}
