package com.fris.begems.evaluation;

import com.fris.begems.committee.Committee;
import com.fris.begems.committee.CommitteeRepository;
import com.fris.begems.director.Director;
import com.fris.begems.director.DirectorRepository;
import org.springframework.stereotype.Component;

/** Names the director or committee an evaluation is about, for titles, notifications and summaries. */
@Component
public class EvaluationSubjects {

    private final DirectorRepository directorRepository;
    private final CommitteeRepository committeeRepository;

    public EvaluationSubjects(DirectorRepository directorRepository, CommitteeRepository committeeRepository) {
        this.directorRepository = directorRepository;
        this.committeeRepository = committeeRepository;
    }

    /** Null for Board evaluations, which have no single subject. */
    public String nameOf(Evaluation evaluation) {
        if (evaluation.getSubjectCommitteeId() != null) {
            return committeeRepository.findById(evaluation.getSubjectCommitteeId()).map(Committee::getName)
                    .orElse(null);
        }
        if (evaluation.getSubjectDirectorId() != null) {
            return directorRepository.findById(evaluation.getSubjectDirectorId()).map(Director::getName)
                    .orElse(null);
        }
        return null;
    }
}
