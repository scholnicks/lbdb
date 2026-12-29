package net.scholnick.lbdb.coverphoto;

import net.scholnick.lbdb.util.NullSafe;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * DefaultCoverProvider - Implementation of CoverProvider that uses Google and OpenLibrary clients to search for cover information by ISBN.
 */
@Service("defaultCoverProvider")
@Primary
public class DefaultCoverProvider implements CoverProvider {
    private GoogleTitleClient  googleTitleClient;
    private GoogleISBNClient   googleISBNClient;
    private OpenLibraryClient  openLibraryClient;
    private HardcoverClient    hardcoverClient;
    private PhotoDownloader    photoDownloader;

    private static final Logger log = LoggerFactory.getLogger(DefaultCoverProvider.class);

    @Override
    public byte[] downloadCover(CoverInquiry inquiry) {
        try {
            log.trace("Searching for cover image for inquiry: {}", inquiry);

            for (CoverProvider provider : List.of(photoDownloader, googleISBNClient, googleTitleClient, openLibraryClient, hardcoverClient)) {
                log.trace("Trying to download cover image for inquiry: {}", provider);
                byte[] data = provider.downloadCover(inquiry);
                if (!NullSafe.isEmpty(data)) {
                    log.info("Found cover image for inquiry: {}", inquiry);
                    return data;
                }
            }

            return null;
        }
        catch (Exception e) {
            log.error("Error downloading cover image for inquiry: {}", inquiry, e);
            return null;
        }
    }

    @Autowired
    public void setGoogleISBNClient(GoogleISBNClient googleISBNClient) {
        this.googleISBNClient = googleISBNClient;
    }

    @Autowired
    public void setGoogleClient(GoogleTitleClient googleTitleClient) {
        this.googleTitleClient = googleTitleClient;
    }

    @Autowired
    public void setOpenLibraryClient(OpenLibraryClient openLibraryClient) {
        this.openLibraryClient = openLibraryClient;
    }

    @Autowired
    public void setHardcoverClient(HardcoverClient hardcoverClient) {
        this.hardcoverClient = hardcoverClient;
    }

    @Autowired
    public void setPhotoDownloader(PhotoDownloader photoDownloader) {
        this.photoDownloader = photoDownloader;
    }
}
