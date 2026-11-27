package cl.duoc.m.mpaz.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "submissions")
public class Submission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_id", nullable = false)
    private Work work;

    @Column(nullable = false)
    private Long studentId;

    @Column(nullable = false, length = 4000)
    private String response;

    private LocalDateTime submittedAt;

    private Integer gradeTenths;

    @Column(length = 2000)
    private String feedback = "";

    @Column(nullable = false)
    private boolean published;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Work getWork() { return work; }
    public void setWork(Work work) { this.work = work; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public Integer getGradeTenths() { return gradeTenths; }
    public void setGradeTenths(Integer gradeTenths) { this.gradeTenths = gradeTenths; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
}
