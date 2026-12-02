package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Analyst note attached to a fraud investigation case.
 */
public class InvestigationNote implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long noteId;
    private Long caseId;
    private String author;
    private String noteText;
    private Timestamp createdAt;

    public InvestigationNote() {
        this.createdAt = Timestamp.from(Instant.now());
    }

    public InvestigationNote(Long caseId, String author, String noteText) {
        this();
        this.caseId = caseId;
        this.author = author;
        this.noteText = noteText;
    }

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getNoteText() { return noteText; }
    public void setNoteText(String noteText) { this.noteText = noteText; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
