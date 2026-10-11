package com.fris.begems.report;

/** The Board Evaluation Report sections whose wording staff may rewrite before the report is approved. */
public enum NarrativeSection {
    EXECUTIVE_SUMMARY("Executive Summary"),
    BACKGROUND("Background"),
    OBJECTIVES("Objectives"),
    SCOPE("Scope"),
    CONCLUSION("Conclusion");

    private final String title;

    NarrativeSection(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
