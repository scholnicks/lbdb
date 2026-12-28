package net.scholnick.lbdb.external;

import net.scholnick.lbdb.domain.Book;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * DefaultExternalDataProvider - Service to get book information from external sources
 */
@Primary
@Service("defaultExternalDataProvider")
public class DefaultExternalDataProvider implements ExternalDataProvider {
    private GoogleDataProvider googleDataProvider;
    private static final Logger log = LoggerFactory.getLogger(DefaultExternalDataProvider.class);

    @Override
    public Book retrieve(String isbn) {
        List<ExternalDataProvider> providers = List.of(googleDataProvider);

        String cleaned = isbn.replaceAll("[^0-9X]", "");

        for (ExternalDataProvider provider : providers) {
            Book book = provider.retrieve(cleaned);
            if (book != null) {
                log.debug("Found book information for ISBN {} from {}", isbn, provider.getClass().getSimpleName());
                return book;
            }
        }

        return null;
    }

    @Autowired
    public void setGoogleDataProvider(GoogleDataProvider googleDataProvider) {
        this.googleDataProvider = googleDataProvider;
    }
}
