package Tic.Implementacao.dto.aula;

import Tic.Implementacao.model.AulaPersonal;
import Tic.Implementacao.model.StatusAula;

import java.time.LocalDate;
import java.time.LocalTime;

/** Aula concreta de personal: só identificação do aluno, sem dados financeiros (revisão A2). */
public record AulaPersonalResponse(Long id, Long agendaPersonalId, Long alunoId, String alunoNome, Long professorId,
                                   String professorNome, LocalDate data, LocalTime horaInicio, LocalTime horaFim,
                                   StatusAula status, String observacao, Long aulaOriginalId) {

    public static AulaPersonalResponse from(AulaPersonal a) {
        return new AulaPersonalResponse(a.getId(),
                a.getAgendaPersonal() == null ? null : a.getAgendaPersonal().getId(),
                a.getAluno() == null ? null : a.getAluno().getId(),
                a.getAluno() == null ? null : a.getAluno().getNome(),
                a.getProfessor() == null ? null : a.getProfessor().getId(),
                a.getProfessor() == null ? null : a.getProfessor().getNome(),
                a.getData(), a.getHoraInicio(), a.getHoraFim(), a.getStatus(), a.getObservacao(),
                a.getAulaOriginal() == null ? null : a.getAulaOriginal().getId());
    }
}
