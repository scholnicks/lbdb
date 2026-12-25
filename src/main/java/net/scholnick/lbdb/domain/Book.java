package net.scholnick.lbdb.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import lombok.experimental.Accessors;

import java.util.*;

import static java.util.stream.Collectors.joining;

/**
 * Book is a representation of a physical or e-book.
 */
@Accessors(chain=true)
@Data
@JsonIgnoreProperties(ignoreUnknown=true)
public final class Book implements Comparable<Book> {
    private Long id;
    private String title;
    private BookType type;
    private Media media;
    private String series;
    private String addedTimestamp;      // TODO: change this to a LocalDateTime
    private String publishedYear;
    private String isbn;
    private String comments;
    private boolean anthology;
    private Integer numberOfPages;
    private List<Author> authors = new ArrayList<>();
    private List<Author> editors = new ArrayList<>();

    @ToString.Exclude private byte[] coverPhoto;
    @ToString.Exclude private String photoUrl;

    /** Parse the year from a release date string in the format "YYYY-MM-DD" or "YYYY". */
    public static String parseYear(String releaseDate) {
        if (releaseDate == null || releaseDate.isBlank()) return null;
        String[] parts = releaseDate.split("-");
        return parts.length > 0 ? parts[0] : null;
    }

    /** Get a comma-separated list of author names, sorted alphabetically. */
    public String getAuthorNames() {
        return getAllAuthors().stream().map(Author::getName).sorted().collect(joining(", "));
    }

    /** Get a set of all authors and editors for this book. */
    public Set<Author> getAllAuthors() {
        Set<Author> all = new HashSet<>(authors);
        all.addAll(editors);
        return all;
    }

    @Override
    public int compareTo(Book o) {
        int cmp = getTitle().compareTo(o.getTitle());
        if (cmp != 0) return cmp;
        return getAuthorNames().compareTo(o.getAuthorNames());
    }

    /** Remove all authors from this book. */
    public Book clearAuthors() {
        authors.clear();
        editors.clear();
        return this;
    }

    /** Add an author to this book if not already present. */
    public Book addAuthor(Author a) {
        if (! authors.contains(a)) {
            authors.add(a);
        }
        return this;
    }

    /** Add an editor to this book if not already present. */
    public Book addEditor(Author a) {
        a.setEditor(true);
        if (! editors.contains(a)) {
            editors.add(a);
        }
        return this;
    }
}
