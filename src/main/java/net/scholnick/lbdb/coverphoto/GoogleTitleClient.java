package net.scholnick.lbdb.coverphoto;

import net.scholnick.lbdb.util.NullSafe;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * GoogleTitleClient - Service to get cover photos from Google Books API
 */
@Service
public class GoogleTitleClient implements CoverProvider {
    private static final Logger log = LoggerFactory.getLogger(GoogleTitleClient.class);

    // cujo is 9781668075777
    private static final String BOOK_SEARCH = "https://www.googleapis.com/books/v1/volumes?q=\"%s\"&printType=books&key=%s";

    private final RestClient restClient;
    private final PhotoDownloader downloader;
    private final String apiKey;

    @Autowired
    public GoogleTitleClient(RestClient restClient, PhotoDownloader downloader) {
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
            String url = BOOK_SEARCH.formatted(URLEncoder.encode(inquiry.title(),StandardCharsets.UTF_8),apiKey);
//            log.info("Downloading book information from {}", url);
            GoogleISBNClient.BookResults results = restClient.get().uri(url).retrieve().body(GoogleISBNClient.BookResults.class);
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

    /** Find an image in the results that matches the book */
    private String findImage(GoogleISBNClient.BookResults results, CoverInquiry inquiry) {
        if (results.items() == null) return null;

        for (GoogleISBNClient.BookResults.BookData data: results.items()) {
            GoogleISBNClient.VolumeInfo info = data.volumeInfo();
            if (info.getImageLinks() != null) {
                return info.getImageLinks().getImageURL();
            }
        }
        return null;
    }
}

