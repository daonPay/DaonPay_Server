package com.daon.daonpay.domain.supportprogram.entity;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import jakarta.persistence.*; import lombok.*;
@Entity @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupportProgram { @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name; @Column(nullable=false) private String region;
 private int minAge; private int maxAge; @Enumerated(EnumType.STRING) private IncomeBracket maxIncomeBracket;
 @Column(length=2000) private String description; private boolean active=true;
 public boolean eligible(int age,String userRegion,IncomeBracket income){return active&&age>=minAge&&age<=maxAge&&income.isAtMost(maxIncomeBracket)&&("ALL".equals(region)||region.equals(userRegion));}}
