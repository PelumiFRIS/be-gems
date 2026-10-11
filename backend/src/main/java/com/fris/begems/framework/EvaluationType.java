package com.fris.begems.framework;

/** Which questionnaire a question belongs to, and what an evaluation assesses. */
public enum EvaluationType {
    BOARD,
    DIRECTOR_PEER,
    /** One board committee, assessed by its members. */
    COMMITTEE,
    /** The board's Chairman, assessed by the directors. */
    CHAIRMAN
}
