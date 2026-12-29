package net.scholnick.lbdb.gui.title;

import net.scholnick.lbdb.BooksDB;
import net.scholnick.lbdb.coverphoto.CoverProvider.CoverInquiry;
import net.scholnick.lbdb.coverphoto.DefaultCoverProvider;
import net.scholnick.lbdb.domain.*;
import net.scholnick.lbdb.external.DefaultExternalDataProvider;
import net.scholnick.lbdb.gui.*;
import net.scholnick.lbdb.service.*;
import net.scholnick.lbdb.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Objects;

import static java.util.stream.Collectors.toList;
import static javax.swing.BorderFactory.*;

/**
 * TitleMaintenance is the GUI component for adding and editing {@link Book} records.
 */
@Component
public final class TitleMaintenance extends AbstractUpdateMaintenance {
    private static final Logger log = LoggerFactory.getLogger(TitleMaintenance.class);

    private JTextField titleField;
    private JTextField seriesField;
    private JTextField publishedYearField;
    private JTextField isbnField;
    private JTextField numberOfPagesField;
    private JCheckBox anthologyCheckBox;
    private JComboBox<BookType> typeCombo;
    private JComboBox<Media> mediaCombo;
    private JTextArea commentsArea;

    private JLabel imageLabel;
    private JButton deleteButton;

    private JTextField authorsSelect;
    private AuthorTable authorsTable;

    private JTextField editorsSelect;
    private AuthorTable editorsTable;

    private Book book;

    private BookService       bookService;
    private AuthorService     authorService;
    private DefaultCoverProvider defaultCoverProvider;
    private DefaultExternalDataProvider externalDataProvider;


    private static final int WIDTH = 128;
    private static final int HEIGHT = 198;

    static final Dimension TEXT_FIELD_SIZE = new Dimension(400,20);

    public TitleMaintenance() {
        super();
        initializeGUI();
        buildGUI();
    }

    /** Add the given author to the given data table and clear the input field */
    private void addAuthor(Author a, AuthorTable dataTable, JTextField inputField) {
        if (a.getId() == null) {
            if (JOptionPane.showConfirmDialog(this, a.getName() + " not found.","Add?", JOptionPane.YES_NO_OPTION) == JOptionPane.NO_OPTION) {
                return;
            }
        }
        dataTable.add(a);
        inputField.setText("");
    }

    /** Show a pop-up menu of authors to select from */
    private void popUpMenu(java.util.List<Author> data, AuthorTable dataPanel, JTextField inputField) {
        JPopupMenu popup = new JPopupMenu();
        for (Author d : data) {
            JMenuItem item = new JMenuItem(d.getName());
            item.addActionListener(_ -> addAuthor(d,dataPanel,inputField));
            popup.add(item);
        }
        popup.pack();
        popup.show(inputField, 0, inputField.getHeight());
        popup.requestFocusInWindow();
    }

    /** Search for authors matching the text in the given input field */
    private java.util.List<Author> searchForAuthors(JTextField inputField) {
        return authorService.search(inputField.getText()).stream().filter(Objects::nonNull).limit(20).collect(toList());
    }

    @Override
    public void clear() {
        anthologyCheckBox.setSelected(false);
        commentsArea.setText("");
        seriesField.setText("");
        titleField.setText("");
        typeCombo.setSelectedIndex(0);
        isbnField.setText("");
        publishedYearField.setText("");
        getAddedDateLabel().setText("");
        numberOfPagesField.setText("");
        authorsSelect.setText("");

        authorsTable.clear();
        editorsTable.clear();

        setDefaultBookIcon();
        book = null;
    }

    /** Set the default book icon into the image label */
    private void setDefaultBookIcon() {
        getImageLabel().setIcon(getDefaultBookIcon());
    }

    private Book getBook() {
        if (book == null) {
            book = new Book();
        }
        return book;
    }

    /** Create a Book object from the data in the form */
    private Book createBookFromFormData() {
        Book b = getBook();

        b.setTitle(titleField.getText());
        b.setSeries(seriesField.getText());
        b.setComments(commentsArea.getText());
        b.setAnthology(anthologyCheckBox.isSelected());
        b.setPublishedYear(publishedYearField.getText());
        b.setType((BookType) typeCombo.getSelectedItem());
        b.setMedia((Media) mediaCombo.getSelectedItem());

        if (! NullSafe.isEmpty(isbnField.getText())) {
            b.setIsbn(isbnField.getText().replace("-",""));
        }

        if (! NullSafe.isEmpty(numberOfPagesField.getText())) {
            b.setNumberOfPages(Integer.parseInt(numberOfPagesField.getText()));
        }

        b.clearAuthors();
        authorsTable.get().forEach(b::addAuthor);
        editorsTable.get().forEach(b::addEditor);

        return b;
    }

    /** Set the current book to the given book and load its data into the form */
    public void setBook(Book b) {
        clear();
        this.book = b;

        SwingUtilities.invokeLater(() -> {
            loadFields(b);
            reload();
        });
    }

    @Override
    protected void saveData() {
        Book b = createBookFromFormData();

        if (NullSafe.isEmpty(b.getTitle())) {
            GUIUtilities.showMessageDialog(this, "Missing title","Missing title");
            return;
        }

        loadCoverImage();
        setBook(b);
        bookService.save(b);
        sendMessage(b.getTitle() + " has been saved.");
    }

    private void loadCoverImage() {
        if (getImageLabel().getIcon() != null && !NullSafe.isEmpty(getBook().getCoverPhoto())) {
            return;
        }

        Thread.startVirtualThread(() -> {
            CoverInquiry coverInquiry = new CoverInquiry(getBook().getIsbn(), getBook().getTitle(), getBook().getPhotoUrl());
            byte[] coverPhoto = defaultCoverProvider.downloadCover(coverInquiry);
            if (!NullSafe.isEmpty(coverPhoto)) {
                getBook().setCoverPhoto(coverPhoto);
                SwingUtilities.invokeLater(() -> {
                    Image image = new ImageIcon(coverPhoto).getImage().getScaledInstance(WIDTH, HEIGHT, Image.SCALE_SMOOTH);
                    getImageLabel().setIcon(new ImageIcon(image));
                    reload();
                    bookService.save(getBook());
                });
            }
        });
    }

    /** Load the fields from the given Book into the form */
    private void loadFields(Book b) {
        titleField.setText(b.getTitle());
        seriesField.setText(b.getSeries());
        commentsArea.setText(b.getComments());
        anthologyCheckBox.setSelected(b.isAnthology());
        typeCombo.setSelectedItem(b.getType());
        publishedYearField.setText(b.getPublishedYear());

        if (b.getNumberOfPages() != null && b.getNumberOfPages() > 0) {
            numberOfPagesField.setText(String.valueOf(b.getNumberOfPages()));
        }

        getAddedDateLabel().setText(b.getAddedTimestamp());

        if (!NullSafe.isEmpty(b.getCoverPhoto())) {
            Image image = new ImageIcon(b.getCoverPhoto()).getImage().getScaledInstance(WIDTH, HEIGHT, Image.SCALE_SMOOTH);
            getImageLabel().setIcon(new ImageIcon(image));
        }
        else {
            setDefaultBookIcon();
        }

        mediaCombo.setSelectedItem(b.getMedia());
        isbnField.setText(b.getIsbn());
        authorsTable.clear();
        b.getAuthors().forEach(authorsTable::add);

        editorsTable.clear();
        b.getEditors().forEach(editorsTable::add);
    }

    /** Search for a book by ISBN and load its data into the form */
    public void searchByIsbn() {
        String isbn = isbnField.getText();
        if (NullSafe.isEmpty(isbn)) {
            GUIUtilities.showMessageDialog(this, "Missing ISBN","Missing ISBN");
            return;
        }
        Book book = externalDataProvider.retrieve(isbn);
        if (book == null) {
            GUIUtilities.showMessageDialog(this, "No book found for ISBN: " + isbn,"No book found");
        }
        else {
            if (book.getAuthors() != null) {
                book.setAuthors( book.getAuthors().stream().map(a -> authorService.find(a.getName())).filter(Objects::nonNull).toList() );
            }

            book.setMedia(Media.BOOK);
            book.setType(BookType.FICTION);

            loadFields(book);
            reload();
        }
    }

    @Autowired
    public void setBookService(BookService bookService) {
        this.bookService = bookService;
    }

    @Autowired
    public void setAuthorService(AuthorService authorService) {
        this.authorService = authorService;
    }

    @Autowired
    public void setDefaultCoverProvider(DefaultCoverProvider defaultCoverProvider) {
        this.defaultCoverProvider = defaultCoverProvider;
    }

    @Autowired
    public void setExternalDataProvider(DefaultExternalDataProvider externalDataProvider) {
        this.externalDataProvider = externalDataProvider;
    }

    // GUI related methods

    /** Initialize the GUI components */
    private void initializeGUI() {
        titleField           = TrimmedTextField.create(45, 255,TEXT_FIELD_SIZE);
        seriesField          = TrimmedTextField.create(45, 255, TEXT_FIELD_SIZE);
        publishedYearField   = TrimmedTextField.create(10, 4, TEXT_FIELD_SIZE);
        isbnField            = TrimmedTextField.create(35, Integer.MAX_VALUE, TEXT_FIELD_SIZE);
        numberOfPagesField   = TrimmedTextField.create(15, 20, TEXT_FIELD_SIZE);
        anthologyCheckBox    = new JCheckBox();

        typeCombo = new JComboBox<>(BookType.values());
        typeCombo.setRenderer(new GUIUtilities.ListCellRenderer());

        mediaCombo = new JComboBox<>(Media.values());
        mediaCombo.setRenderer(new GUIUtilities.ListCellRenderer());

        authorsTable = new AuthorTable();
        editorsTable = new AuthorTable();

        commentsArea = new JTextArea(5, 44);
        commentsArea.setLineWrap(true);
        commentsArea.setBorder(BorderFactory.createLineBorder(Color.white));
        GUIUtilities.setSizes(commentsArea,new Dimension(400,75));
    }

    @Override
    protected void buildGUI() {
        setLayout(new BorderLayout());
        JPanel p = new JPanel();
        p.add(getImageLabel());
        add(p, BorderLayout.WEST);
        add(getInputPanel(), BorderLayout.CENTER);
        add(getButtonPanel(), BorderLayout.SOUTH);
    }

    @Override
    protected JPanel getButtonPanel() {
        JPanel p = new JPanel();
        p.add(getSaveButton());
        p.add(getDeleteButton());
        p.add(getClearButton());
        return p;
    }

    /** Get the authors selection text field, creating it if necessary */
    private JTextField getAuthorsSelect() {
        if (authorsSelect == null) {
            authorsSelect = new JTextField(30);
            GUIUtilities.setSizes(authorsSelect,TEXT_FIELD_SIZE);
            authorsSelect.addActionListener(_ -> {
                var data = searchForAuthors(authorsSelect);
                if (data.isEmpty()) {
                    addAuthor(new Author().setName(authorsSelect.getText()),authorsTable,authorsSelect);
                }
                else if (data.size() == 1) {
                    addAuthor(data.getFirst(),authorsTable,authorsSelect);
                }
                else {
                    popUpMenu(data,authorsTable,authorsSelect);
                }
            });
        }
        return authorsSelect;
    }

    @Override
    protected void resetFocus() {
        titleField.requestFocus();
    }

    /** Get the image label, creating it if necessary */
    private JLabel getImageLabel() {
        if (imageLabel == null) {
            imageLabel = new JLabel();
            imageLabel.setIconTextGap(0);
            imageLabel.setBorder(null);
            imageLabel.setText(null);
            imageLabel.setOpaque(false);

            Dimension d = new Dimension(WIDTH,HEIGHT);
            imageLabel.setPreferredSize(d);
            imageLabel.setSize(d);
            imageLabel.setMaximumSize(d);
            imageLabel.setMinimumSize(d);

            imageLabel.setIcon(getDefaultBookIcon());
            imageLabel.setTransferHandler(new CoverImageTransferHandler(imageLabel, bytes -> getBook().setCoverPhoto(bytes), WIDTH, HEIGHT));
        }
        return imageLabel;
    }

    private Icon getDefaultBookIcon() {
        return new ImageIcon(Objects.requireNonNull(getClass().getResource("/images/book_icon_48.png")));
    }

    /** Get the editors selection text field, creating it if necessary */
    private JTextField getEditorsSelect() {
        if (editorsSelect == null) {
            editorsSelect = new JTextField(30);
            GUIUtilities.setSizes(editorsSelect,TEXT_FIELD_SIZE);
            editorsSelect.addActionListener(_ -> {
                var data = searchForAuthors(editorsSelect);
                if (data.isEmpty()) {
                    addAuthor(new Author().setName(editorsSelect.getText()),editorsTable,editorsSelect);
                }
                else if (data.size() == 1) {
                    addAuthor(data.getFirst(),editorsTable,editorsSelect);
                }
                else {
                    popUpMenu(data,editorsTable,editorsSelect);
                }
            });
        }
        return editorsSelect;
    }

    /** Get the delete button, creating it if necessary */
    private JButton getDeleteButton() {
        if (deleteButton == null) {
            deleteButton = GUIUtilities.createButton("Delete");
            deleteButton.addActionListener(_ -> {
                if (JOptionPane.showConfirmDialog(this, "Delete Book?") == JOptionPane.YES_OPTION) {
                    bookService.delete(book);
                    sendMessage(book.getTitle() + "has been deleted");
                    clear();
                }
            });
        }
        return deleteButton;
    }

    @Override
    protected JPanel getInputPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(createCompoundBorder(createEtchedBorder(), createEmptyBorder(5, 5, 5, 5)));
        GUIUtilities.setSizes(p,new Dimension(BooksDB.WINDOW_SIZE.width - 20,BooksDB.WINDOW_SIZE.height-150));

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = gbc.gridy = 0;
        gbc.gridheight = 1;
        gbc.gridwidth = 1;
        gbc.weighty = 1.00;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.NONE;

        Insets indentInsets = new Insets(0, 0, 0, 0);

        double labelWeight = .10;
        double inputWeight = .90;

        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("ISBN"), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;

        JPanel isbnSearchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER,0,0));
        isbnSearchPanel.setBorder(BorderFactory.createEmptyBorder());
        isbnSearchPanel.add(isbnField);
        JLabel searchIcon = new JLabel(new ImageIcon(Objects.requireNonNull(getClass().getResource("/images/search_icon_16.png"))));
        searchIcon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        searchIcon.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
               searchByIsbn();
            }
        });
        isbnSearchPanel.add(searchIcon);
        p.add(isbnSearchPanel, gbc);

        gbc.gridy++;
        gbc.weightx = labelWeight;
        gbc.gridx = 0;

        p.add(LabelFactory.createLabel("Title"), gbc);
        gbc.weightx = inputWeight;
        gbc.gridx++;
        gbc.insets = indentInsets;
        p.add(titleField, gbc);

        // Start of Authors

        gbc.gridy++;
        gbc.weightx = labelWeight;
        gbc.gridx = 0;
        p.add(LabelFactory.createLabel("Authors"), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;
        JPanel authorSearchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        authorSearchPanel.setBorder(BorderFactory.createEmptyBorder());
        authorSearchPanel.add(getAuthorsSelect());
        p.add(authorSearchPanel, gbc);

        gbc.gridy++;
        gbc.weightx = labelWeight;
        gbc.gridx = 0;
        p.add(LabelFactory.createLabel(""), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;

        JScrollPane authorsScroll = new JScrollPane(authorsTable,JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        GUIUtilities.setSizes(authorsScroll,new Dimension(AuthorTable.SIZE.width+30,AuthorTable.SIZE.height+30));
        p.add(authorsScroll, gbc);

        // End of Authors

        // Start of Editors

        gbc.gridy++;
        gbc.weightx = labelWeight;
        gbc.gridx = 0;
        p.add(LabelFactory.createLabel("Editors"), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;
        JPanel editorSearchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        editorSearchPanel.add(getEditorsSelect());
        p.add(editorSearchPanel, gbc);

        gbc.gridy++;
        gbc.weightx = labelWeight;
        gbc.gridx = 0;
        p.add(LabelFactory.createLabel(""), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;

        JScrollPane editorsScroll = new JScrollPane(editorsTable,JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        GUIUtilities.setSizes(editorsScroll,new Dimension(AuthorTable.SIZE.width+30,AuthorTable.SIZE.height+30));
        p.add(editorsScroll, gbc);

        // End of Editors

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Series"), gbc);
        gbc.gridx++;
        gbc.insets = indentInsets;
        gbc.weightx = inputWeight;
        p.add(seriesField, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Type"), gbc);
        gbc.gridx++;
        gbc.insets = indentInsets;
        gbc.weightx = inputWeight;
        p.add(typeCombo, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Media"), gbc);
        gbc.gridx++;
        gbc.insets = indentInsets;
        gbc.weightx = inputWeight;
        p.add(mediaCombo, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Year Published"), gbc);
        gbc.gridx++;
        gbc.insets = indentInsets;
        gbc.weightx = inputWeight;
        p.add(publishedYearField, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Number of Pages"), gbc);
        gbc.gridx++;
        gbc.insets = indentInsets;
        gbc.weightx = inputWeight;
        p.add(numberOfPagesField, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Anthology"), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;
        p.add(anthologyCheckBox, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        gbc.weightx = labelWeight;
        p.add(LabelFactory.createLabel("Comments"), gbc);
        gbc.gridx++;
        gbc.weightx = inputWeight;
        p.add(new JScrollPane(commentsArea), gbc);

        return p;
    }
}
