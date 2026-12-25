package net.scholnick.lbdb.external;

import net.scholnick.lbdb.domain.Book;

/**
 * ExternalDataProvider defines a service that can retrieve book information from external sources.
 */
@FunctionalInterface
public interface ExternalDataProvider {
    /** Retrieve book information from an external source given an ISBN. */
    Book retrieve(String isbn);
}
