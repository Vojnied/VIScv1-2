package cz.vsb.fei.jat.domain;

import java.math.BigDecimal;

/**
 * One row of a report: a label (movie, customer, branch, month, ...), the
 * number of rented items and the money they brought.
 */
public record CountRow(String label, long count, BigDecimal amount) {
}
