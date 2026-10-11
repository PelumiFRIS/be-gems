package com.fris.begems;

import static org.assertj.core.api.Assertions.assertThat;

import com.fris.begems.approval.dto.ApprovalRequest;
import com.fris.begems.auth.dto.AuthResponse;
import com.fris.begems.board.dto.BoardSummary;
import com.fris.begems.director.dto.DirectorSummary;
import com.fris.begems.evaluation.ConfidentialityMode;
import com.fris.begems.evaluation.dto.AddRespondentRequest;
import com.fris.begems.evaluation.dto.CreateEvaluationRequest;
import com.fris.begems.evaluation.dto.EvaluationSummary;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.report.NarrativeSection;
import com.fris.begems.report.dto.NarrativeRequest;
import com.fris.begems.report.dto.NarrativeSummary;
import com.fris.begems.report.dto.ReportNarratives;
import com.fris.begems.response.dto.SaveResponseRequest;
import com.fris.begems.support.IntegrationTestSupport;
import com.fris.begems.user.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ReportNarrativeFlowTest extends IntegrationTestSupport {

    @Test
    void staffRewriteReportSectionsUntilTheReportIsApproved() {
        AuthResponse admin = signup(uniqueEmail(), "Narrative Org");
        AuthResponse cs = createCompanySecretaryAndLogin(admin.accessToken());
        AuthResponse evaluator = createUserAndLogin(admin.accessToken(), "Eve", "Evaluator", Role.EVALUATOR);
        BoardSummary board = createBoard(admin.accessToken(), "Board of Directors");
        DirectorSummary member = createDirector(admin.accessToken(), board.id(), "Bola Board");
        AuthResponse memberLogin = inviteDirectorAndLogin(cs.accessToken(), member);
        UUID evaluationId = scoredBoardEvaluation(cs, board, member, memberLogin);

        ReportNarratives initial = narratives(cs.accessToken(), evaluationId);
        assertThat(initial.editable()).isTrue();
        assertThat(initial.sections()).extracting(NarrativeSummary::section).containsExactly(NarrativeSection.values());
        assertThat(initial.sections()).allMatch(s -> s.editedText() == null);
        assertThat(section(initial, NarrativeSection.OBJECTIVES).generatedText())
                .startsWith("The evaluation was designed to:\n\n- assess how effectively the Board");
        String generatedSummary = section(initial, NarrativeSection.EXECUTIVE_SUMMARY).generatedText();
        assertThat(generatedSummary).contains("assessed the Board across");
        assertThat(report(cs.accessToken(), evaluationId)).contains("assessed the Board across");

        ReportNarratives updated = put(cs.accessToken(), evaluationId, NarrativeSection.EXECUTIVE_SUMMARY,
                "  The Board performed well in 2026.\n\n- Strong strategy oversight\n- Clear <risk> appetite  ");
        NarrativeSummary summary = section(updated, NarrativeSection.EXECUTIVE_SUMMARY);
        assertThat(summary.editedText()).isEqualTo(
                "The Board performed well in 2026.\n\n- Strong strategy oversight\n- Clear <risk> appetite");
        assertThat(summary.updatedByName()).isNotBlank();
        assertThat(summary.generatedText()).isEqualTo(generatedSummary);
        put(evaluator.accessToken(), evaluationId, NarrativeSection.CONCLUSION, "We thank the Board.");

        String draft = report(cs.accessToken(), evaluationId);
        assertThat(draft).contains("<p>The Board performed well in 2026.</p>", "<li>Strong strategy oversight</li>",
                "Clear &lt;risk&gt; appetite", "We thank the Board.").doesNotContain("assessed the Board across");

        assertThat(putStatus(cs.accessToken(), evaluationId, "BACKGROUND", "   ")).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(putStatus(cs.accessToken(), evaluationId, "METHODOLOGY", "x")).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(restTemplate.exchange("/api/evaluations/" + evaluationId + "/report-narratives", HttpMethod.GET,
                authedRequest(memberLogin.accessToken()), String.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ReportNarratives reset = restTemplate.exchange(
                "/api/evaluations/" + evaluationId + "/report-narratives/CONCLUSION", HttpMethod.DELETE,
                authedRequest(cs.accessToken()), ReportNarratives.class).getBody();
        assertThat(section(reset, NarrativeSection.CONCLUSION).editedText()).isNull();
        assertThat(report(cs.accessToken(), evaluationId)).doesNotContain("We thank the Board.");

        String approvals = "/api/evaluations/" + evaluationId + "/report-approval/approve";
        for (int i = 0; i < 4; i++) {
            restTemplate.exchange(approvals, HttpMethod.POST, authedRequest(cs.accessToken(), new ApprovalRequest(null)),
                    String.class);
        }
        assertThat(restTemplate.exchange(approvals, HttpMethod.POST,
                authedRequest(cs.accessToken(), new ApprovalRequest("Board meeting of 2 October 2026")),
                String.class).getStatusCode()).isEqualTo(HttpStatus.OK);

        ReportNarratives locked = narratives(cs.accessToken(), evaluationId);
        assertThat(locked.editable()).isFalse();
        assertThat(locked.lockedReason()).isEqualTo("The report has been approved, so its text can no longer be changed");
        assertThat(putStatus(cs.accessToken(), evaluationId, "BACKGROUND", "Too late")).isEqualTo(HttpStatus.CONFLICT);
        assertThat(report(memberLogin.accessToken(), evaluationId)).contains("The Board performed well in 2026.");
    }

    @Test
    void onlyBoardReportsHaveEditableText() {
        AuthResponse admin = signup(uniqueEmail(), "Narrative Peer Org");
        AuthResponse cs = createCompanySecretaryAndLogin(admin.accessToken());
        BoardSummary board = createBoard(admin.accessToken(), "Board of Directors");
        DirectorSummary member = createDirector(admin.accessToken(), board.id(), "Bola Board");
        UUID peer = createEvaluation(cs, board, EvaluationType.DIRECTOR_PEER, member.id());
        assertThat(restTemplate.exchange("/api/evaluations/" + peer + "/report-narratives", HttpMethod.GET,
                authedRequest(cs.accessToken()), String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        UUID unscored = createEvaluation(cs, board, EvaluationType.BOARD, null);
        assertThat(putStatus(cs.accessToken(), unscored, "BACKGROUND", "Early")).isEqualTo(HttpStatus.CONFLICT);
        AuthResponse otherAdmin = signup(uniqueEmail(), "Other Narrative Org");
        assertThat(restTemplate.exchange("/api/evaluations/" + unscored + "/report-narratives", HttpMethod.GET,
                authedRequest(otherAdmin.accessToken()), String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private UUID scoredBoardEvaluation(AuthResponse cs, BoardSummary board, DirectorSummary respondent,
            AuthResponse respondentLogin) {
        UUID evaluationId = createEvaluation(cs, board, EvaluationType.BOARD, null);
        restTemplate.exchange("/api/evaluations/" + evaluationId + "/respondents", HttpMethod.POST,
                authedRequest(cs.accessToken(), new AddRespondentRequest(respondent.id(),
                        ConfidentialityMode.CONFIDENTIAL)), String.class);
        restTemplate.exchange("/api/evaluations/" + evaluationId + "/launch", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class);
        QuestionSummary[] questions = restTemplate.exchange(
                "/api/frameworks/active/questions?evaluationType=BOARD", HttpMethod.GET,
                authedRequest(cs.accessToken()), QuestionSummary[].class).getBody();
        for (QuestionSummary question : questions) {
            restTemplate.exchange("/api/my-evaluations/" + evaluationId + "/responses/" + question.id(),
                    HttpMethod.PUT, authedRequest(respondentLogin.accessToken(), new SaveResponseRequest(4, null, null)),
                    String.class);
        }
        restTemplate.exchange("/api/my-evaluations/" + evaluationId + "/submit", HttpMethod.POST,
                authedRequest(respondentLogin.accessToken()), String.class);
        restTemplate.exchange("/api/evaluations/" + evaluationId + "/close", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class);
        assertThat(restTemplate.exchange("/api/evaluations/" + evaluationId + "/scores/calculate", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        return evaluationId;
    }

    private UUID createEvaluation(AuthResponse cs, BoardSummary board, EvaluationType type, UUID subjectId) {
        ResponseEntity<EvaluationSummary> created = restTemplate.exchange("/api/evaluations", HttpMethod.POST,
                authedRequest(cs.accessToken(), new CreateEvaluationRequest(board.id(), type, subjectId, 2026)),
                EvaluationSummary.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return created.getBody().id();
    }

    private ReportNarratives narratives(String token, UUID evaluationId) {
        ResponseEntity<ReportNarratives> response = restTemplate.exchange(
                "/api/evaluations/" + evaluationId + "/report-narratives", HttpMethod.GET, authedRequest(token),
                ReportNarratives.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ReportNarratives put(String token, UUID evaluationId, NarrativeSection section, String text) {
        ResponseEntity<ReportNarratives> response = restTemplate.exchange(
                "/api/evaluations/" + evaluationId + "/report-narratives/" + section, HttpMethod.PUT,
                authedRequest(token, new NarrativeRequest(text)), ReportNarratives.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private HttpStatus putStatus(String token, UUID evaluationId, String section, String text) {
        return HttpStatus.valueOf(restTemplate.exchange(
                "/api/evaluations/" + evaluationId + "/report-narratives/" + section, HttpMethod.PUT,
                authedRequest(token, new NarrativeRequest(text)), String.class).getStatusCode().value());
    }

    private String report(String token, UUID evaluationId) {
        ResponseEntity<String> response = restTemplate.exchange("/api/evaluations/" + evaluationId + "/report",
                HttpMethod.GET, authedRequest(token), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private static NarrativeSummary section(ReportNarratives narratives, NarrativeSection section) {
        return narratives.sections().stream().filter(s -> s.section() == section).findFirst().orElseThrow();
    }
}
