package com.fris.begems;

import static org.assertj.core.api.Assertions.assertThat;

import com.fris.begems.auth.dto.AuthResponse;
import com.fris.begems.board.dto.BoardSummary;
import com.fris.begems.committee.dto.CommitteeSummary;
import com.fris.begems.committee.dto.CreateCommitteeRequest;
import com.fris.begems.director.DirectorClassification;
import com.fris.begems.director.dto.DirectorSummary;
import com.fris.begems.evaluation.ConfidentialityMode;
import com.fris.begems.evaluation.dto.AddRespondentRequest;
import com.fris.begems.evaluation.dto.CreateEvaluationRequest;
import com.fris.begems.evaluation.dto.EvaluationDetail;
import com.fris.begems.evaluation.dto.EvaluationSummary;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.ResponseType;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.response.dto.SaveResponseRequest;
import com.fris.begems.support.IntegrationTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class EvaluationTypesFlowTest extends IntegrationTestSupport {

    @Test
    void committeeAndChairmanEvaluationsAreScoredReportedAndSummarisedInTheBoardReport() {
        AuthResponse admin = signup(uniqueEmail(), "Evaluation Types Org");
        AuthResponse cs = createCompanySecretaryAndLogin(admin.accessToken());
        BoardSummary board = createBoard(admin.accessToken(), "Board of Directors");
        DirectorSummary member = createDirector(admin.accessToken(), board.id(), "Ngozi Member",
                DirectorClassification.INDEPENDENT_NON_EXECUTIVE_DIRECTOR);
        AuthResponse memberLogin = inviteDirectorAndLogin(cs.accessToken(), member);

        assertThat(questionCount(cs, EvaluationType.COMMITTEE)).isEqualTo(13);
        assertThat(questionCount(cs, EvaluationType.CHAIRMAN)).isEqualTo(15);

        // Creation rules.
        assertThat(createStatus(cs, board.id(), EvaluationType.COMMITTEE, null, null))
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(createStatus(cs, board.id(), EvaluationType.COMMITTEE, null, UUID.randomUUID()))
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(createStatus(cs, board.id(), EvaluationType.BOARD, null, UUID.randomUUID()))
                .isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<String> noChairman = restTemplate.exchange("/api/evaluations", HttpMethod.POST,
                authedRequest(cs.accessToken(),
                        new CreateEvaluationRequest(board.id(), EvaluationType.CHAIRMAN, null, 2026, null)),
                String.class);
        assertThat(noChairman.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(noChairman.getBody()).contains("Mark a director as Chairman");

        DirectorSummary chairman = createDirector(admin.accessToken(), board.id(), "Chidi Chairman",
                DirectorClassification.CHAIRMAN);
        AuthResponse chairmanLogin = inviteDirectorAndLogin(cs.accessToken(), chairman);
        CommitteeSummary committee = restTemplate.exchange("/api/committees", HttpMethod.POST,
                authedRequest(admin.accessToken(),
                        new CreateCommitteeRequest(board.id(), "Audit Committee", "Quarterly", null)),
                CommitteeSummary.class).getBody();

        // Committee evaluation: ratings of 5 and 3 average 4.00.
        EvaluationSummary committeeEvaluation = create(cs, board.id(), EvaluationType.COMMITTEE, null,
                committee.id()).getBody();
        assertThat(committeeEvaluation.subjectCommitteeId()).isEqualTo(committee.id());
        assertThat(committeeEvaluation.subjectName()).isEqualTo("Audit Committee");
        runEvaluation(cs, committeeEvaluation.id(), EvaluationType.COMMITTEE, chairmanLogin, chairman,
                memberLogin, member, 5, 3);

        ResponseEntity<String> committeeReport = report(cs.accessToken(), committeeEvaluation.id());
        assertThat(committeeReport.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(committeeReport.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .contains("Audit%20Committee%20-%20Committee%20Evaluation%20Report%202026.html");
        assertThat(committeeReport.getBody()).contains("Committee Evaluation Report", "Audit Committee",
                "4.00 / 5.00", "Results by Dimension", "Strengths", "Areas for Development",
                "Comment on: What does the committee do particularly well?");
        assertThat(committeeReport.getBody()).doesNotContain("Chidi Chairman", "Ngozi Member");
        assertThat(report(memberLogin.accessToken(), committeeEvaluation.id()).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // Chairman evaluation: the subject is the board's Chairman; ratings of 4 and 2 average 3.00.
        EvaluationSummary chairmanEvaluation = create(cs, board.id(), EvaluationType.CHAIRMAN, null, null)
                .getBody();
        assertThat(chairmanEvaluation.subjectDirectorId()).isEqualTo(chairman.id());
        assertThat(chairmanEvaluation.subjectName()).isEqualTo("Chidi Chairman");
        runEvaluation(cs, chairmanEvaluation.id(), EvaluationType.CHAIRMAN, chairmanLogin, chairman,
                memberLogin, member, 4, 2);

        ResponseEntity<String> chairmanReport = report(cs.accessToken(), chairmanEvaluation.id());
        assertThat(chairmanReport.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(chairmanReport.getBody()).contains("Chairman Evaluation Report", "Chidi Chairman",
                "3.00 / 5.00", "Strictly confidential");
        setCompanySecretaryAccess(admin.accessToken(), admin.user().id(), false);
        assertThat(report(admin.accessToken(), chairmanEvaluation.id()).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(report(admin.accessToken(), committeeEvaluation.id()).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(report(chairmanLogin.accessToken(), chairmanEvaluation.id()).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // The same year's Board report summarises both.
        EvaluationSummary boardEvaluation = create(cs, board.id(), EvaluationType.BOARD, null, null).getBody();
        runEvaluation(cs, boardEvaluation.id(), EvaluationType.BOARD, chairmanLogin, chairman, memberLogin,
                member, 4, 4);
        String boardReport = report(cs.accessToken(), boardEvaluation.id()).getBody();
        assertThat(boardReport).contains("Committee evaluations",
                "1 committee was also evaluated through a dedicated committee questionnaire in 2026.",
                "A dedicated Chairman evaluation was also completed for 2026, with an overall score of 3.00 / 5.00");
    }

    private HttpStatus createStatus(AuthResponse cs, UUID boardId, EvaluationType type, UUID subjectDirectorId,
            UUID subjectCommitteeId) {
        return HttpStatus.valueOf(restTemplate.exchange("/api/evaluations", HttpMethod.POST,
                authedRequest(cs.accessToken(),
                        new CreateEvaluationRequest(boardId, type, subjectDirectorId, 2026, subjectCommitteeId)),
                String.class).getStatusCode().value());
    }

    private ResponseEntity<EvaluationSummary> create(AuthResponse cs, UUID boardId, EvaluationType type,
            UUID subjectDirectorId, UUID subjectCommitteeId) {
        return restTemplate.exchange("/api/evaluations", HttpMethod.POST, authedRequest(cs.accessToken(),
                new CreateEvaluationRequest(boardId, type, subjectDirectorId, 2026, subjectCommitteeId)),
                EvaluationSummary.class);
    }

    private void runEvaluation(AuthResponse cs, UUID evaluationId, EvaluationType type, AuthResponse firstLogin,
            DirectorSummary first, AuthResponse secondLogin, DirectorSummary second, int firstRating,
            int secondRating) {
        for (DirectorSummary director : List.of(first, second)) {
            ResponseEntity<EvaluationDetail> added = restTemplate.exchange(
                    "/api/evaluations/" + evaluationId + "/respondents", HttpMethod.POST,
                    authedRequest(cs.accessToken(),
                            new AddRespondentRequest(director.id(), ConfidentialityMode.CONFIDENTIAL)),
                    EvaluationDetail.class);
            assertThat(added.getStatusCode()).isEqualTo(HttpStatus.OK);
        }
        post(cs, "/api/evaluations/" + evaluationId + "/launch");
        for (QuestionSummary question : questions(cs, type)) {
            if (question.responseType() == ResponseType.NARRATIVE) {
                save(firstLogin, evaluationId, question.id(),
                        new SaveResponseRequest(null, "Comment on: " + question.text(), null));
                continue;
            }
            save(firstLogin, evaluationId, question.id(), new SaveResponseRequest(firstRating, null, null));
            save(secondLogin, evaluationId, question.id(), new SaveResponseRequest(secondRating, null, null));
        }
        post(firstLogin, "/api/my-evaluations/" + evaluationId + "/submit");
        post(secondLogin, "/api/my-evaluations/" + evaluationId + "/submit");
        post(cs, "/api/evaluations/" + evaluationId + "/close");
        post(cs, "/api/evaluations/" + evaluationId + "/scores/calculate");
    }

    private void post(AuthResponse user, String path) {
        ResponseEntity<String> response = restTemplate.exchange(path, HttpMethod.POST,
                authedRequest(user.accessToken()), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private void save(AuthResponse respondent, UUID evaluationId, UUID questionId, SaveResponseRequest request) {
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/my-evaluations/" + evaluationId + "/responses/" + questionId, HttpMethod.PUT,
                authedRequest(respondent.accessToken(), request), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private QuestionSummary[] questions(AuthResponse cs, EvaluationType type) {
        return restTemplate.exchange("/api/frameworks/active/questions?evaluationType=" + type, HttpMethod.GET,
                authedRequest(cs.accessToken()), QuestionSummary[].class).getBody();
    }

    private int questionCount(AuthResponse cs, EvaluationType type) {
        return questions(cs, type).length;
    }

    private DirectorSummary createDirector(String adminToken, UUID boardId, String name,
            DirectorClassification classification) {
        ResponseEntity<DirectorSummary> response = restTemplate.exchange("/api/directors", HttpMethod.POST,
                authedRequest(adminToken, directorRequest(boardId, name, uniqueEmail(), classification)),
                DirectorSummary.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private ResponseEntity<String> report(String token, UUID evaluationId) {
        return restTemplate.exchange("/api/evaluations/" + evaluationId + "/report", HttpMethod.GET,
                authedRequest(token), String.class);
    }
}
