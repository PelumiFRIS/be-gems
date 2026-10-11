package com.fris.begems;

import static org.assertj.core.api.Assertions.assertThat;

import com.fris.begems.auth.dto.AuthResponse;
import com.fris.begems.board.dto.BoardSummary;
import com.fris.begems.director.DirectorClassification;
import com.fris.begems.director.dto.DirectorSummary;
import com.fris.begems.evaluation.ConfidentialityMode;
import com.fris.begems.evaluation.dto.AddRespondentRequest;
import com.fris.begems.evaluation.dto.CreateEvaluationRequest;
import com.fris.begems.evaluation.dto.EvaluationSummary;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.dto.FrameworkDetail;
import com.fris.begems.framework.dto.FrameworkOption;
import com.fris.begems.framework.dto.FrameworkSelectionRequest;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.response.dto.QuestionWithAnswer;
import com.fris.begems.response.dto.SaveResponseRequest;
import com.fris.begems.support.IntegrationTestSupport;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FrameworkSelectionFlowTest extends IntegrationTestSupport {

    @Test
    void cbn2023IsSeededAsADraftWithEveryQuestionnaireAndWeightsSummingToOneHundredPercent() {
        AuthResponse admin = signup(uniqueEmail(), "Framework Seed Org");

        FrameworkOption[] options = list(admin);
        assertThat(options).extracting(FrameworkOption::code).containsExactly("CBN_2023", "NCCG_2018");
        FrameworkOption cbn = options[0];
        assertThat(cbn.draft()).isTrue();
        assertThat(cbn.selected()).isFalse();
        assertThat(options[1].selected()).isTrue();
        assertThat(options[1].draft()).isFalse();
        assertThat(cbn.dimensionCount()).isEqualTo(18);
        assertThat(cbn.questionCounts()).isEqualTo(Map.of(EvaluationType.BOARD, 46L,
                EvaluationType.DIRECTOR_PEER, 28L, EvaluationType.COMMITTEE, 13L, EvaluationType.CHAIRMAN, 15L));

        FrameworkDetail selected = select(admin, cbn.id()).getBody();
        assertThat(selected.code()).isEqualTo("CBN_2023");
        assertThat(selected.dimensions().stream().map(d -> d.defaultWeightPct())
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("100.00");
    }

    @Test
    void newEvaluationsUseTheChosenFrameworkWhileExistingOnesKeepTheirs() {
        AuthResponse admin = signup(uniqueEmail(), "Framework Choice Org");
        AuthResponse cs = createCompanySecretaryAndLogin(admin.accessToken());
        BoardSummary board = createBoard(admin.accessToken(), "Board of Directors");
        DirectorSummary director = restTemplate.exchange("/api/directors", HttpMethod.POST,
                authedRequest(admin.accessToken(), directorRequest(board.id(), "Ngozi Member", uniqueEmail(),
                        DirectorClassification.NON_EXECUTIVE_DIRECTOR)),
                DirectorSummary.class).getBody();
        AuthResponse directorLogin = inviteDirectorAndLogin(cs.accessToken(), director);

        UUID nccgEvaluation = createBoardEvaluation(cs, board.id(), director.id());
        UUID cbnId = Arrays.stream(list(admin)).filter(f -> f.code().equals("CBN_2023")).findFirst().orElseThrow()
                .id();

        assertThat(select(directorLogin, cbnId).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(select(admin, UUID.randomUUID()).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(select(cs, cbnId).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(restTemplate.exchange("/api/frameworks/active/questions?evaluationType=BOARD", HttpMethod.GET,
                authedRequest(cs.accessToken()), QuestionSummary[].class).getBody()).hasSize(46);

        UUID cbnEvaluation = createBoardEvaluation(cs, board.id(), director.id());
        restTemplate.exchange("/api/evaluations/" + nccgEvaluation + "/launch", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class);
        restTemplate.exchange("/api/evaluations/" + cbnEvaluation + "/launch", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class);

        QuestionWithAnswer[] nccgQuestions = myQuestions(directorLogin, nccgEvaluation);
        QuestionWithAnswer[] cbnQuestions = myQuestions(directorLogin, cbnEvaluation);
        assertThat(nccgQuestions).hasSize(58);
        assertThat(cbnQuestions).hasSize(46);
        assertThat(cbnQuestions[0].dimensionName()).isEqualTo("Board Composition");
        assertThat(cbnQuestions[cbnQuestions.length - 1].text())
                .isEqualTo("What should the Board improve to strengthen governance of the bank?");
        assertThat(Arrays.stream(cbnQuestions)
                .filter(q -> q.text().equals(
                        "The Board oversees the bank's application of the Nigerian Sustainable Banking Principles."))
                .findFirst().orElseThrow().dimensionName()).isEqualTo("ESG/Sustainability");

        for (QuestionWithAnswer question : cbnQuestions) {
            SaveResponseRequest answer = question.responseType().name().equals("NARRATIVE")
                    ? new SaveResponseRequest(null, "Comment", null)
                    : new SaveResponseRequest(4, null, null);
            restTemplate.exchange("/api/my-evaluations/" + cbnEvaluation + "/responses/" + question.questionId(),
                    HttpMethod.PUT, authedRequest(directorLogin.accessToken(), answer), String.class);
        }
        restTemplate.exchange("/api/my-evaluations/" + cbnEvaluation + "/submit", HttpMethod.POST,
                authedRequest(directorLogin.accessToken()), String.class);
        restTemplate.exchange("/api/evaluations/" + cbnEvaluation + "/close", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class);
        assertThat(restTemplate.exchange("/api/evaluations/" + cbnEvaluation + "/scores/calculate", HttpMethod.POST,
                authedRequest(cs.accessToken()), String.class).getStatusCode()).isEqualTo(HttpStatus.OK);

        String report = restTemplate.exchange("/api/evaluations/" + cbnEvaluation + "/report", HttpMethod.GET,
                authedRequest(cs.accessToken()), String.class).getBody();
        assertThat(report).contains("CBN Corporate Governance Guidelines (2023)", "4.00 / 5.00", "80.00%");
    }

    private FrameworkOption[] list(AuthResponse user) {
        return restTemplate.exchange("/api/frameworks", HttpMethod.GET, authedRequest(user.accessToken()),
                FrameworkOption[].class).getBody();
    }

    private ResponseEntity<FrameworkDetail> select(AuthResponse user, UUID frameworkId) {
        ResponseEntity<String> response = restTemplate.exchange("/api/frameworks/active", HttpMethod.PUT,
                authedRequest(user.accessToken(), new FrameworkSelectionRequest(frameworkId)), String.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(response.getStatusCode()).build();
        }
        return restTemplate.exchange("/api/frameworks/active", HttpMethod.GET, authedRequest(user.accessToken()),
                FrameworkDetail.class);
    }

    private UUID createBoardEvaluation(AuthResponse cs, UUID boardId, UUID directorId) {
        EvaluationSummary created = restTemplate.exchange("/api/evaluations", HttpMethod.POST,
                authedRequest(cs.accessToken(), new CreateEvaluationRequest(boardId, EvaluationType.BOARD, null,
                        2026)),
                EvaluationSummary.class).getBody();
        restTemplate.exchange("/api/evaluations/" + created.id() + "/respondents", HttpMethod.POST,
                authedRequest(cs.accessToken(), new AddRespondentRequest(directorId, ConfidentialityMode.CONFIDENTIAL)),
                String.class);
        return created.id();
    }

    private QuestionWithAnswer[] myQuestions(AuthResponse user, UUID evaluationId) {
        return restTemplate.exchange("/api/my-evaluations/" + evaluationId + "/questions", HttpMethod.GET,
                authedRequest(user.accessToken()), QuestionWithAnswer[].class).getBody();
    }
}
