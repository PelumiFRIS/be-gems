package com.fris.begems.report;

import static com.fris.begems.report.ReportFormat.date;
import static com.fris.begems.report.ReportFormat.outOfFive;
import static com.fris.begems.report.ReportFormat.plural;
import static com.fris.begems.report.ReportFormat.score;

import com.fris.begems.evaluation.RespondentStatus;
import com.fris.begems.framework.Dimension;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.Question;
import com.fris.begems.report.ReportHtmlBuilder.Column;
import com.fris.begems.report.ResponseStatistics.QuestionResult;
import com.fris.begems.response.Response;
import com.fris.begems.scoring.EvaluationScore;
import com.fris.begems.scoring.ScoreScopeType;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** The report for a Committee or Chairman evaluation: one subject, rated by the board's directors. */
@Component
class SubjectReportWriter {

    private static final BigDecimal STRENGTH_THRESHOLD = new BigDecimal("3.70");
    private static final int HIGHLIGHT_LIMIT = 5;

    byte[] write(ReportContext ctx, String subjectName) {
        boolean chairman = ctx.evaluation().getEvaluationType() == EvaluationType.CHAIRMAN;
        String kind = chairman ? "Chairman" : "Committee";
        String org = ctx.organization().getName();
        int year = ctx.evaluation().getYear();
        List<QuestionResult> rated = ResponseStatistics.questionResults(ctx.questions(), submittedResponses(ctx));

        ReportHtmlBuilder html = new ReportHtmlBuilder(subjectName + " — " + kind + " Evaluation Report " + year);
        html.cover(chairman ? "Strictly confidential" : "Confidential", kind + " Evaluation Report", subjectName,
                List.of(
                        new String[] {"Organisation", org},
                        new String[] {"Board", ctx.board().getName()},
                        new String[] {"Evaluation year", String.valueOf(year)},
                        new String[] {"Evaluation period", ReportFormat.period(ctx.evaluation().getStartDate(),
                                ctx.evaluation().getCloseDate())},
                        new String[] {"Report generated", date(ctx.generatedOn())}));

        html.heading("Confidentiality Notice")
                .paragraph(chairman
                        ? "This report contains a confidential assessment of " + subjectName + "'s performance as "
                                + "Chairman of the Board of " + org + ". It is intended only for the Chairman and "
                                + "those responsible for the board evaluation process."
                        : "This report sets out the directors' assessment of the " + subjectName + " of " + org
                                + ". It is intended for the Board and those responsible for the board evaluation "
                                + "process.")
                .paragraph("Ratings are reported as averages and written comments are not attributed to the "
                        + "directors who made them.");
        html.contents();

        summary(html, ctx, subjectName, kind);
        dimensions(html, ctx);
        strengths(html, rated);
        developmentAreas(html, rated);
        comments(html, ctx);
        appendix(html, ctx);

        html.footer(subjectName + " · " + kind + " Evaluation Report " + year + " · " + org + " · Generated "
                + date(ctx.generatedOn()) + " by BE-GEMS · " + (chairman ? "Strictly confidential" : "Confidential"));
        return html.toBytes();
    }

    private void summary(ReportHtmlBuilder html, ReportContext ctx, String subjectName, String kind) {
        html.section("Summary of Results");
        BigDecimal overall = ctx.scoreOf(ScoreScopeType.OVERALL).map(EvaluationScore::getRawScore).orElse(null);
        long submitted = submittedCount(ctx);
        html.figures(List.of(
                new String[] {"Overall score", outOfFive(overall), ctx.maturityLabelFor(overall)},
                new String[] {"Participation", submitted + " of " + ctx.respondents().size(),
                        "questionnaires submitted"},
                new String[] {"Dimensions assessed", String.valueOf(ctx.scoresOf(ScoreScopeType.DIMENSION).size()),
                        kind.toLowerCase() + " questionnaire"}));
        if (overall != null) {
            html.paragraph((kind.equals("Committee") ? "The " : "") + subjectName + " received an overall score of " + outOfFive(overall) + ", based on "
                    + plural(submitted, "submitted response", "submitted responses") + "."
                    + ctx.maturityFor(overall).map(m -> " This corresponds to governance maturity Level "
                            + m.getLevel() + " (" + m.getLabel() + ").").orElse(""));
        }
    }

    private void dimensions(ReportHtmlBuilder html, ReportContext ctx) {
        html.section("Results by Dimension");
        Map<UUID, Dimension> dimensions = ctx.dimensionsById();
        List<List<String>> rows = ctx.scoresOf(ScoreScopeType.DIMENSION).stream()
                .filter(s -> dimensions.containsKey(s.getDimensionId()))
                .sorted(Comparator.comparing(s -> dimensions.get(s.getDimensionId()).getDisplayOrder()))
                .map(s -> List.of(dimensions.get(s.getDimensionId()).getName(), score(s.getRawScore()),
                        Objects.requireNonNullElse(ctx.maturityLabelFor(s.getRawScore()), "")))
                .toList();
        if (rows.isEmpty()) {
            html.note("No ratings were received.");
            return;
        }
        html.table(List.of(Column.text("Dimension"), Column.number("Score"), Column.text("Maturity")), rows);
    }

    private void strengths(ReportHtmlBuilder html, List<QuestionResult> rated) {
        html.section("Strengths");
        List<QuestionResult> strengths = rated.stream()
                .filter(r -> r.average().compareTo(STRENGTH_THRESHOLD) >= 0)
                .sorted(Comparator.comparing(QuestionResult::average).reversed())
                .limit(HIGHLIGHT_LIMIT).toList();
        if (strengths.isEmpty() && !rated.isEmpty()) {
            html.paragraph("No statement was rated at " + score(STRENGTH_THRESHOLD)
                    + " or above. The highest-rated statements were:");
            strengths = rated.stream().sorted(Comparator.comparing(QuestionResult::average).reversed()).limit(3)
                    .toList();
        }
        statementBullets(html, strengths);
    }

    private void developmentAreas(ReportHtmlBuilder html, List<QuestionResult> rated) {
        html.section("Areas for Development");
        List<QuestionResult> weaker = rated.stream()
                .filter(r -> r.average().compareTo(STRENGTH_THRESHOLD) < 0)
                .sorted(Comparator.comparing(QuestionResult::average))
                .limit(HIGHLIGHT_LIMIT).toList();
        if (weaker.isEmpty() && !rated.isEmpty()) {
            html.paragraph("Every statement was rated at " + score(STRENGTH_THRESHOLD)
                    + " or above. The lowest-rated statements, which offer the most room for growth, were:");
            weaker = rated.stream().sorted(Comparator.comparing(QuestionResult::average)).limit(3).toList();
        }
        statementBullets(html, weaker);
    }

    private void comments(ReportHtmlBuilder html, ReportContext ctx) {
        html.section("Directors' Comments");
        Map<Question, List<String>> comments = ResponseStatistics.comments(ctx.questions(), submittedResponses(ctx));
        if (comments.isEmpty()) {
            html.note("No written comments were received.");
            return;
        }
        comments.forEach((question, texts) -> {
            html.subheading(question.getText());
            html.quotes(texts);
        });
    }

    private void appendix(ReportHtmlBuilder html, ReportContext ctx) {
        html.pageBreak().heading("Appendix — Statement results");
        Map<UUID, String> dimensionNames = ctx.dimensions().stream()
                .collect(Collectors.toMap(Dimension::getId, Dimension::getName));
        html.table(List.of(Column.text("Statement"), Column.text("Dimension"), Column.number("Average"),
                        Column.number("Ratings")),
                ResponseStatistics.questionResults(ctx.questions(), submittedResponses(ctx)).stream()
                        .map(r -> List.of(r.question().getText(),
                                dimensionNames.getOrDefault(r.question().getDimensionId(), ""),
                                score(r.average()), String.valueOf(r.responseCount())))
                        .toList());
        html.subheading("Participation");
        html.table(List.of(Column.text("Respondents"), Column.number("Invited"), Column.number("Submitted")),
                List.of(List.of("Directors", String.valueOf(ctx.respondents().size()),
                        String.valueOf(submittedCount(ctx)))));
    }

    private static void statementBullets(ReportHtmlBuilder html, List<QuestionResult> results) {
        if (results.isEmpty()) {
            html.note("No ratings were received.");
            return;
        }
        html.bullets(results.stream().map(r -> r.question().getText() + " (" + score(r.average()) + ")").toList());
    }

    private static List<Response> submittedResponses(ReportContext ctx) {
        return ctx.responsesFrom(ctx.respondents().stream()
                .filter(r -> r.getStatus() == RespondentStatus.SUBMITTED).toList());
    }

    private static long submittedCount(ReportContext ctx) {
        return ctx.respondents().stream().filter(r -> r.getStatus() == RespondentStatus.SUBMITTED).count();
    }
}
