package net.scholnick.lbdb.coverphoto;

import net.scholnick.lbdb.external.GoogleDataProvider.BookResults;
import net.scholnick.lbdb.util.NullSafe;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

/**
 * GoogleISBNClient - Service to get cover photos from Google Books API
 */
@Service
public class GoogleISBNClient extends AbstractGoogleCoverClient {
    private static final Logger log = LoggerFactory.getLogger(GoogleISBNClient.class);

    // cujo is 9781668075777
    private static final String ISBN_SEARCH = "https://www.googleapis.com/books/v1/volumes?key=%s&q=isbn:%s&maxResults=1";

    private final RestClient restClient;
    private final PhotoDownloader downloader;
    private final String apiKey;

    @Autowired
    public GoogleISBNClient(RestClient restClient, PhotoDownloader downloader) {
        this.restClient = restClient;
        this.downloader   = downloader;
        this.apiKey       = NullSafe.getPassword("google-books-api-token");
    }

    @Override
    public byte[] downloadCover(CoverInquiry inquiry) {
        if (NullSafe.isEmpty(inquiry.isbn()) && NullSafe.isEmpty(inquiry.title())) {
            return null;
        }

        try {
            String url = ISBN_SEARCH.formatted(apiKey,inquiry.isbn());
//            log.info("Downloading book information from {}", url);
            BookResults results = restClient.get().uri(url).retrieve().body(BookResults.class);
            if (results != null) {
                String imageUrl = findImage(results,inquiry);
                if (imageUrl != null) {
                    return downloader.downloadImage(imageUrl);
                }
            }
        }
        catch (RestClientException e) {
            log.error("Unable to retrieve photo {}",e.getMessage());
        }
        return null;
    }
}

