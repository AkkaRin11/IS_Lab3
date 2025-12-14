package ru.akkarin.is_lab2.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import ru.akkarin.is_lab2.domain.ImportHistory;
import ru.akkarin.is_lab2.service.AuthService;
import ru.akkarin.is_lab2.service.ImportHistoryService;

import java.util.List;

@CssImport("./styles/shared-styles-import.css")
@Route("import")
@AnonymousAllowed
public class ImportView extends VerticalLayout implements BeforeEnterObserver {

    private final ImportHistoryService historyService;
    private final AuthService authService;

    private Grid<ImportHistory> historyGrid;

    public ImportView(AuthService authService, ImportHistoryService historyService) {
        this.authService = authService;
        this.historyService = historyService;

        setSizeFull();
        setPadding(false);
        setMargin(false);
        setSpacing(false);
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        Div backgroundDiv = new Div();
        backgroundDiv.addClassName("import-background");
        backgroundDiv.setSizeFull();

        Div container = new Div();
        container.addClassName("import-container");

        H2 title = new H2("Импорт объектов из XML");

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes(".xml");
        upload.setMaxFiles(1);

        Button importButton = new Button("Импортировать");
        importButton.addClassName("import-button");
        importButton.setEnabled(false);

        Button backButton = new Button("Назад");
        backButton.addClassName("back-button");
        backButton.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("main")));

        Div actions = new Div(importButton, backButton);
        actions.addClassName("import-actions");

        upload.addSucceededListener(event -> importButton.setEnabled(true));

        importButton.addClickListener(e -> {
            try {
                String username = authService.getCurrentUsername().orElse("unknown");
                String fileName = buffer.getFileName();

                int countAdded = historyService.processImport(buffer.getInputStream(), fileName, username);

                Notification notification = new Notification(
                        "Импорт выполнен успешно! Добавлено объектов: " + countAdded, 3000);
                notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                notification.open();

                refreshHistoryGrid();
            } catch (Exception ex) {
                Notification notification = new Notification(
                        "Ошибка при импорте: " + ex.getMessage(), 5000);
                notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
                notification.open();
                ex.printStackTrace();

                refreshHistoryGrid();
            }
        });

        container.add(title, upload, actions);

        historyGrid = new Grid<>(ImportHistory.class, false);
        historyGrid.addColumn(ImportHistory::getId).setHeader("ID").setAutoWidth(true).setSortable(true);
        historyGrid.addColumn(ImportHistory::getUsername).setHeader("Пользователь").setAutoWidth(true)
                .setSortable(true);
        historyGrid.addColumn(ImportHistory::getStatus).setHeader("Статус").setAutoWidth(true).setSortable(true);
        historyGrid.addColumn(ImportHistory::getCountAdded).setHeader("Добавлено объектов").setAutoWidth(true)
                .setFlexGrow(1).setSortable(true);
        historyGrid.addColumn(ImportHistory::getTimestamp).setHeader("Время").setAutoWidth(true).setSortable(true);

        historyGrid.addComponentColumn(history -> {
            if (history.getStatus() == ru.akkarin.is_lab2.enm.ImportStatus.SUCCESS) {
                com.vaadin.flow.component.html.Anchor downloadLink = new com.vaadin.flow.component.html.Anchor(
                        new com.vaadin.flow.server.StreamResource(history.getFileName(),
                                () -> historyService.getImportFile(history.getObjectName())),
                        "Скачать");
                downloadLink.getElement().setAttribute("download", true);
                return downloadLink;
            } else {
                return new com.vaadin.flow.component.html.Span("-");
            }
        }).setHeader("Файл").setAutoWidth(true);

        historyGrid.setWidthFull();
        refreshHistoryGrid();

        container.add(historyGrid);
        backgroundDiv.add(container);
        add(backgroundDiv);
    }

    private void refreshHistoryGrid() {
        String username = authService.getCurrentUsername().orElse("unknown");
        boolean isAdmin = authService.isAdmin();

        List<ImportHistory> histories = isAdmin ? historyService.findAllHistories()
                : historyService.findByUsername(username);
        historyGrid.setItems(histories);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent beforeEnterEvent) {
        if (!authService.isAuthenticated()) {
            beforeEnterEvent.forwardTo("login");
        }
    }
}
