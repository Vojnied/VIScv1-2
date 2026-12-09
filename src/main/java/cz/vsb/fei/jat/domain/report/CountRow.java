package cz.vsb.fei.jat.domain.report;

import java.math.BigDecimal;

//One row of a report: label, number of rented items and their price
public record CountRow(String label, long count, BigDecimal amount) {
}
