package com.chaitanya.library.repository;

import com.chaitanya.library.entity.BorrowRecord;
import com.chaitanya.library.entity.BorrowStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    long countByMemberIdAndStatus(Long memberId, BorrowStatus status);

    boolean existsByBookIdAndMemberIdAndStatus(Long bookId, Long memberId, BorrowStatus status);

    boolean existsByBookId(Long bookId);

    boolean existsByMemberIdAndStatus(Long memberId, BorrowStatus status);

    @Query("SELECT r FROM BorrowRecord r JOIN FETCH r.book JOIN FETCH r.member WHERE r.member.id = :memberId ORDER BY r.borrowDate DESC")
    List<BorrowRecord> findHistoryByMemberId(@Param("memberId") Long memberId);

    @Query("SELECT r FROM BorrowRecord r JOIN FETCH r.book JOIN FETCH r.member WHERE r.status = :status AND r.dueDate < :today")
    List<BorrowRecord> findOverdue(@Param("status") BorrowStatus status, @Param("today") LocalDate today);

    @Query("SELECT r FROM BorrowRecord r JOIN FETCH r.book JOIN FETCH r.member ORDER BY r.id DESC")
    List<BorrowRecord> findAllWithDetails();

    @Query("SELECT r FROM BorrowRecord r JOIN FETCH r.book JOIN FETCH r.member WHERE r.id = :id")
    java.util.Optional<BorrowRecord> findByIdWithDetails(@Param("id") Long id);
}
