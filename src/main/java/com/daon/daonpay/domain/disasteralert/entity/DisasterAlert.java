package com.daon.daonpay.domain.disasteralert.entity;
import jakarta.persistence.*; import java.time.Instant; import lombok.Getter; import lombok.NoArgsConstructor;
@Entity @Table(name="disaster_alerts", indexes=@Index(name="idx_disaster_alerts_sent",columnList="sent_at")) @Getter @NoArgsConstructor
public class DisasterAlert { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(name="sent_at",nullable=false) private Instant sentAt; @Column(nullable=false,length=120) private String region; @Column(nullable=false,length=40) private String type; @Column(nullable=false,length=30) private String level; @Column(nullable=false,length=1000) private String message; @Column(nullable=false,length=300) private String actions;
 public DisasterAlert(String region,String type,String level,String message,int created) { this.sentAt=Instant.now();this.region=region;this.type=type;this.level=level;this.message=message;this.actions="PROPOSAL_CREATED:"+created; } }
