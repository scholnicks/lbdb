package net.scholnick.lbdb.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.experimental.Accessors;
import net.scholnick.lbdb.util.NullSafe;

import java.util.*;

/**
 * Author is a representation of a book author.
 */
@Accessors(chain=true)
@Data
@JsonIgnoreProperties(ignoreUnknown=true)
public final class Author {
    private Long id;
    private String name;
    private boolean editor;

    /** Create a list of authors from a collection of names. */
    public static List<Author> from(Collection<String> names) {
        return NullSafe.stream(names).map(name -> new Author().setName(name)).toList();
    }
}
