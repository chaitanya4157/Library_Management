package com.chaitanya.library.controller;

import com.chaitanya.library.dto.BorrowRequest;
import com.chaitanya.library.dto.BorrowResponse;
import com.chaitanya.library.service.BorrowService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/borrowings")
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @GetMapping
    public List<BorrowResponse> all() {
        return borrowService.getAllRecords();
    }

    @GetMapping("/active")
    public List<BorrowResponse> active() {
        return borrowService.getActiveRecords();
    }

    @PostMapping
    public ResponseEntity<BorrowResponse> borrow(@Valid @RequestBody BorrowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(borrowService.borrowBook(request));
    }

    @PutMapping("/{recordId}/return")
    public BorrowResponse returnBook(@PathVariable Long recordId) {
        return borrowService.returnBook(recordId);
    }

    @GetMapping("/member/{memberId}")
    public List<BorrowResponse> memberHistory(@PathVariable Long memberId) {
        return borrowService.getMemberHistory(memberId);
    }

    @GetMapping("/overdue")
    public List<BorrowResponse> overdue() {
        return borrowService.getOverdueBooks();
    }
}
