package cz.vsb.fei.jat.domain.report;

import java.math.BigDecimal;

public record CountRow(String label, long count, BigDecimal amount) {
}
