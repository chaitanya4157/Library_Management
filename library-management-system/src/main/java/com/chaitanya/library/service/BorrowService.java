package com.chaitanya.library.service;

import com.chaitanya.library.dto.BorrowRequest;
import com.chaitanya.library.dto.BorrowResponse;
import com.chaitanya.library.entity.Book;
import com.chaitanya.library.entity.BorrowRecord;
import com.chaitanya.library.entity.BorrowStatus;
import com.chaitanya.library.entity.Member;
import com.chaitanya.library.exception.BusinessRuleException;
import com.chaitanya.library.exception.ResourceNotFoundException;
import com.chaitanya.library.repository.BookRepository;
import com.chaitanya.library.repository.BorrowRecordRepository;
import com.chaitanya.library.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Core business logic: borrowing and returning books.
 * Each method is @Transactional, so if anything fails, ALL database changes are rolled back (ACID).
 */
@Service
public class BorrowService {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;

    private final int loanDays;
    private final int finePerDay;
    private final int maxActiveBorrows;

    public BorrowService(BookRepository bookRepository,
                         MemberRepository memberRepository,
                         BorrowRecordRepository borrowRecordRepository,
                         @Value("${library.loan-days:14}") int loanDays,
                         @Value("${library.fine-per-day:5}") int finePerDay,
                         @Value("${library.max-active-borrows:3}") int maxActiveBorrows) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.loanDays = loanDays;
        this.finePerDay = finePerDay;
        this.maxActiveBorrows = maxActiveBorrows;
    }

    @Transactional
    public BorrowResponse borrowBook(BorrowRequest request) {
        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id " + request.bookId()));
        Member member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with id " + request.memberId()));

        if (book.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("No copies of '" + book.getTitle() + "' are available right now");
        }
        if (borrowRecordRepository.existsByBookIdAndMemberIdAndStatus(book.getId(), member.getId(), BorrowStatus.BORROWED)) {
            throw new BusinessRuleException("Member has already borrowed this book and not returned it");
        }
        long active = borrowRecordRepository.countByMemberIdAndStatus(member.getId(), BorrowStatus.BORROWED);
        if (active >= maxActiveBorrows) {
            throw new BusinessRuleException("Borrow limit reached: a member can hold at most " + maxActiveBorrows + " books");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        LocalDate today = LocalDate.now();
        BorrowRecord record = new BorrowRecord(book, member, today, today.plusDays(loanDays));
        BorrowRecord saved = borrowRecordRepository.save(record);
        return BorrowResponse.from(saved);
    }

    @Transactional
    public BorrowResponse returnBook(Long recordId) {
        BorrowRecord record = borrowRecordRepository.findByIdWithDetails(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found with id " + recordId));

        if (record.getStatus() == BorrowStatus.RETURNED) {
            throw new BusinessRuleException("This book has already been returned");
        }

        LocalDate today = LocalDate.now();
        long daysLate = ChronoUnit.DAYS.between(record.getDueDate(), today);
        int fine = daysLate > 0 ? (int) daysLate * finePerDay : 0;

        record.setReturnDate(today);
        record.setFine(fine);
        record.setStatus(BorrowStatus.RETURNED);

        Book book = record.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        BorrowRecord saved = borrowRecordRepository.save(record);
        return BorrowResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> getMemberHistory(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new ResourceNotFoundException("Member not found with id " + memberId);
        }
        return borrowRecordRepository.findHistoryByMemberId(memberId).stream()
                .map(BorrowResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> getOverdueBooks() {
        return borrowRecordRepository.findOverdue(BorrowStatus.BORROWED, LocalDate.now()).stream()
                .map(BorrowResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> getAllRecords() {
        return borrowRecordRepository.findAllWithDetails().stream()
                .map(BorrowResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> getActiveRecords() {
        return borrowRecordRepository.findAllWithDetails().stream()
                .filter(r -> r.getStatus() == BorrowStatus.BORROWED)
                .map(BorrowResponse::from)
                .toList();
    }
}
