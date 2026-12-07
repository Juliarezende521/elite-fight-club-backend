package Tic.Implementacao.dto.agenda;

import Tic.Implementacao.model.AgendaPersonal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

/** Agenda recorrente de personal: só identificação do aluno, sem dados financeiros (revisão A2). */
public record AgendaPersonalResponse(Long id, Long alunoId, String alunoNome, Long professorId, String professorNome,
                                     DayOfWeek diaSemana, LocalTime horaInicial, LocalTime horaFinal,
                                     LocalDate dataInicio, Boolean ativo) {

    public static AgendaPersonalResponse from(AgendaPersonal a) {
        return new AgendaPersonalResponse(a.getId(),
                a.getAluno() == null ? null : a.getAluno().getId(),
                a.getAluno() == null ? null : a.getAluno().getNome(),
                a.getProfessor() == null ? null : a.getProfessor().getId(),
                a.getProfessor() == null ? null : a.getProfessor().getNome(),
                a.getDiaSemana(), a.getHoraInicial(), a.getHoraFinal(), a.getDataInicio(), a.getAtivo());
    }
}
