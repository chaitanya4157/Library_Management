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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BorrowServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private BorrowRecordRepository borrowRecordRepository;

    private BorrowService borrowService;
    private Book book;
    private Member member;

    @BeforeEach
    void setUp() {
        borrowService = new BorrowService(bookRepository, memberRepository, borrowRecordRepository, 14, 5, 3);

        book = new Book("Clean Code", "Robert Martin", "9780132350884", 2);
        book.setId(1L);
        member = new Member("Chaitanya", "chaitanya@example.com", "9876543210");
        member.setId(10L);
    }

    @Test
    void borrowBook_success_reducesAvailableCopies() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));
        when(borrowRecordRepository.existsByBookIdAndMemberIdAndStatus(1L, 10L, BorrowStatus.BORROWED)).thenReturn(false);
        when(borrowRecordRepository.countByMemberIdAndStatus(10L, BorrowStatus.BORROWED)).thenReturn(0L);
        when(borrowRecordRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowResponse response = borrowService.borrowBook(new BorrowRequest(1L, 10L));

        assertEquals(1, book.getAvailableCopies());
        assertEquals("BORROWED", response.status());
        assertEquals(LocalDate.now().plusDays(14), response.dueDate());
        verify(bookRepository).save(book);
    }

    @Test
    void borrowBook_noCopiesAvailable_throwsException() {
        book.setAvailableCopies(0);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));

        assertThrows(BusinessRuleException.class, () -> borrowService.borrowBook(new BorrowRequest(1L, 10L)));
        verify(borrowRecordRepository, never()).save(any());
    }

    @Test
    void borrowBook_limitReached_throwsException() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));
        when(borrowRecordRepository.existsByBookIdAndMemberIdAndStatus(1L, 10L, BorrowStatus.BORROWED)).thenReturn(false);
        when(borrowRecordRepository.countByMemberIdAndStatus(10L, BorrowStatus.BORROWED)).thenReturn(3L);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> borrowService.borrowBook(new BorrowRequest(1L, 10L)));
        assertTrue(ex.getMessage().contains("limit"));
    }

    @Test
    void borrowBook_bookNotFound_throwsException() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> borrowService.borrowBook(new BorrowRequest(99L, 10L)));
    }

    @Test
    void returnBook_onTime_noFine() {
        book.setAvailableCopies(1);
        BorrowRecord record = new BorrowRecord(book, member, LocalDate.now().minusDays(5), LocalDate.now().plusDays(9));
        record.setId(100L);
        when(borrowRecordRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(record));
        when(borrowRecordRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowResponse response = borrowService.returnBook(100L);

        assertEquals(0, response.fine());
        assertEquals("RETURNED", response.status());
        assertEquals(2, book.getAvailableCopies());
    }

    @Test
    void returnBook_late_calculatesFine() {
        book.setAvailableCopies(1);
        // due 4 days ago -> 4 days late -> 4 * 5 = 20
        BorrowRecord record = new BorrowRecord(book, member, LocalDate.now().minusDays(18), LocalDate.now().minusDays(4));
        record.setId(101L);
        when(borrowRecordRepository.findByIdWithDetails(101L)).thenReturn(Optional.of(record));
        when(borrowRecordRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowResponse response = borrowService.returnBook(101L);

        assertEquals(20, response.fine());
    }

    @Test
    void returnBook_alreadyReturned_throwsException() {
        BorrowRecord record = new BorrowRecord(book, member, LocalDate.now().minusDays(5), LocalDate.now().plusDays(9));
        record.setStatus(BorrowStatus.RETURNED);
        when(borrowRecordRepository.findByIdWithDetails(102L)).thenReturn(Optional.of(record));

        assertThrows(BusinessRuleException.class, () -> borrowService.returnBook(102L));
    }
}
