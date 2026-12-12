package com.chaitanya.library.dto;

import com.chaitanya.library.entity.BorrowRecord;

import java.time.LocalDate;

public record BorrowResponse(
        Long recordId,
        Long bookId,
        String bookTitle,
        Long memberId,
        String memberName,
        LocalDate borrowDate,
        LocalDate dueDate,
        LocalDate returnDate,
        int fine,
        String status
) {
    public static BorrowResponse from(BorrowRecord r) {
        return new BorrowResponse(
                r.getId(),
                r.getBook().getId(),
                r.getBook().getTitle(),
                r.getMember().getId(),
                r.getMember().getName(),
                r.getBorrowDate(),
                r.getDueDate(),
                r.getReturnDate(),
                r.getFine(),
                r.getStatus().name());
    }
}
