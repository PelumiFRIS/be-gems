package com.fris.begems.report;

import com.fris.begems.framework.EvaluationType;
import java.math.BigDecimal;

/** A scored Committee or Chairman evaluation from the same board and year, summarised in the Board report. */
record SubjectResult(EvaluationType type, String subjectName, BigDecimal overall, String maturityLabel) {
}
