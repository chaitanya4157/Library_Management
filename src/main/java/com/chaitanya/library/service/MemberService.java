package com.chaitanya.library.service;

import com.chaitanya.library.dto.MemberRequest;
import com.chaitanya.library.entity.BorrowStatus;
import com.chaitanya.library.entity.Member;
import com.chaitanya.library.exception.BusinessRuleException;
import com.chaitanya.library.exception.DuplicateResourceException;
import com.chaitanya.library.exception.ResourceNotFoundException;
import com.chaitanya.library.repository.BorrowRecordRepository;
import com.chaitanya.library.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;

    public MemberService(MemberRepository memberRepository, BorrowRecordRepository borrowRecordRepository) {
        this.memberRepository = memberRepository;
        this.borrowRecordRepository = borrowRecordRepository;
    }

    @Transactional
    public Member addMember(MemberRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Member with email " + request.email() + " already exists");
        }
        Member member = new Member(request.name(), request.email(), request.phone());
        return memberRepository.save(member);
    }

    @Transactional(readOnly = true)
    public List<Member> getAllMembers() {
        return memberRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Member getMember(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with id " + id));
    }

    @Transactional
    public void deleteMember(Long id) {
        Member member = getMember(id);
        if (borrowRecordRepository.existsByMemberIdAndStatus(id, BorrowStatus.BORROWED)) {
            throw new BusinessRuleException("Member still has unreturned books");
        }
        memberRepository.delete(member);
    }
}
