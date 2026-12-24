package net.scholnick.lbdb.external;

import net.scholnick.lbdb.domain.Book;

/**
 * ExternalDataProvider defines a service that can retrieve book information from external sources.
 */
@FunctionalInterface
public interface ExternalDataProvider {
    Book retrieve(String isbn);
}
