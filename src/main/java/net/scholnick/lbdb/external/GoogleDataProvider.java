package net.scholnick.lbdb.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.experimental.Accessors;
import net.scholnick.lbdb.domain.*;
import net.scholnick.lbdb.util.NullSafe;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * GoogleDataProvider - Service to get book information from Google Books API
 */
@Service
public class GoogleDataProvider implements ExternalDataProvider {
    private static final Logger log = LoggerFactory.getLogger(GoogleDataProvider.class);

    // cujo is 9781668075777
    private static final String ISBN_SEARCH = "https://www.googleapis.com/books/v1/volumes?key=%s&q=isbn:%s&maxResults=1";

    private final RestClient restClient;
    private final String apiKey;

    @Autowired
    public GoogleDataProvider(RestClient restClient) {
        this.restClient = restClient;
        this.apiKey     = NullSafe.getPassword("google-books-api-token");
    }

    @Override
    public Book retrieve(String isbn) {
        if (NullSafe.isEmpty(isbn)) return null;

        String url = ISBN_SEARCH.formatted(apiKey, isbn);
//            log.info("Downloading book information from {}", url);
        BookResults results = restClient.get().uri(url).retrieve().body(BookResults.class);
        if (results == null || results.items().isEmpty()) return null;

        VolumeInfo v = results.items().getFirst().volumeInfo();
        if (v == null) return null;

        return new Book()
            .setIsbn(isbn)
            .setTitle(v.getTitle())
            .setAuthors(v.getAuthors() != null ? v.getAuthors().stream().map(name -> new Author().setName(name)).toList() : List.of())
            .setNumberOfPages(v.getPageCount())
            .setPublishedYear(v.getPublishedDate())
            .setPhotoUrl(v.getImageLinks() != null ? v.getImageLinks().getImageURL() : null);
    }

    /** VolumeInfo - VolumeInfo from Google Books API */
    @Accessors(chain=true)
    @Data
    @JsonIgnoreProperties(ignoreUnknown=true)
    public static final class VolumeInfo {
        private ImageLinks imageLinks;
        private String title;
        private String publishedDate;
        private int pageCount;
        private List<String> authors;

        /** Returns the ISBN-13 identifier for this volume, or null if not found. */
        public record ImageLinks(String smallThumbnail, String thumbnail) {
            public String getImageURL() {
                return thumbnail != null ? thumbnail.replace("&edge=curl","") : smallThumbnail.replace("&edge=curl","");
            }
        }
    }

    /** BookResults record to hold results from Google Books API */
    public record BookResults(List<BookData> items) {
        public record BookData(VolumeInfo volumeInfo) {}
    }
}

