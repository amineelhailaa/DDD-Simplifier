package com.yourname.dddplugin.ui;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.ValidationInfo;
import com.intellij.ui.CheckboxTree;
import com.intellij.ui.CheckedTreeNode;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.yourname.dddplugin.core.DddTreeModel;
import com.yourname.dddplugin.core.DddTreeModel.Layer;
import com.yourname.dddplugin.core.DddTreeModel.Node;
import com.yourname.dddplugin.core.TemplateValidator;
import com.yourname.dddplugin.core.TemplateValidator.ValidationResult;
import com.yourname.dddplugin.persistence.DddTemplateDto;
import com.yourname.dddplugin.persistence.DddTemplateSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Enumeration;

/**
 * Wizard dialog for creating a new DDD scaffold.
 *
 * <p>Extends {@link DialogWrapper} so IntelliJ manages lifecycle, theming, 4K-scaling,
 * focus, and the OK / Cancel button bar automatically.
 *
 * <h3>MVP roles</h3>
 * <ul>
 *   <li><b>View</b> — this class. Owns no business logic; all validation delegates to
 *       {@link TemplateValidator} and all persistence delegates to
 *       {@link DddTemplateSettings}.</li>
 *   <li><b>Model/Presenter</b> — {@link TemplateComboModel}. Decouples the combo box from
 *       the persistence layer and is independently testable.</li>
 *   <li><b>Domain model</b> — {@link DddTreeModel}. Holds the canonical checked/unchecked
 *       state; the tree widget reads from and writes to it via helpers.</li>
 * </ul>
 *
 * <h3>Usage (Phase 4 Action)</h3>
 * <pre>{@code
 * DddWizardDialog dialog = new DddWizardDialog(project);
 * if (dialog.showAndGet()) {
 *     String contextName = dialog.getContextName();
 *     DddTreeModel model  = dialog.getTreeModel();
 *     // pass to GenerationOrchestrator
 * }
 * }</pre>
 */
public class DddWizardDialog extends DialogWrapper {

    // -------------------------------------------------------------------------
    // UI components
    // -------------------------------------------------------------------------

    private JBTextField contextNameField;
    private JComboBox<String> templateCombo;
    private CheckboxTree checkboxTree;
    private CheckedTreeNode treeRoot;

    // -------------------------------------------------------------------------
    // MVP collaborators
    // -------------------------------------------------------------------------

    /** Live domain model — kept in sync by syncTreeToModel() / applyModelToTree(). */
    private DddTreeModel treeModel;

    /** Combo box model/presenter — decouples the combo from DddTemplateSettings. */
    private TemplateComboModel templateComboModel;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    /**
     * @param project the current project; may be {@code null} for application-modal dialogs.
     */
    public DddWizardDialog(@Nullable Project project) {
        super(project);
        setTitle("New DDD Bounded Context");
        setOKButtonText("Generate");

        // Start with all nodes selected (full scaffold default).
        treeModel = new DddTreeModel();

        // Inject settings into combo model; model never fetches the singleton itself.
        templateComboModel = new TemplateComboModel(DddTemplateSettings.getInstance());

        // DialogWrapper contract: init() must be the last call in the constructor.
        init();
    }

    // -------------------------------------------------------------------------
    // DialogWrapper — createCenterPanel
    // -------------------------------------------------------------------------

    /**
     * Builds and returns the main content panel.
     *
     * <p>Layout (GridBagLayout):
     * <pre>
     * Row 0: [Label: "Bounded Context Name:"] [JBTextField               ]
     * Row 1: [Label: "Load Template:"       ] [JComboBox                 ]
     * Row 2: [JButton: "Save as Template"   ] (spans 2 cols)
     * Row 3: [CheckboxTree in JBScrollPane  ] (spans 2 cols, fills space)
     * </pre>
     */
    @Override
    @Nullable
    protected JComponent createCenterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 4, 4, 4);

        // ---- Row 0: Context Name ------------------------------------------------
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(new JLabel("Bounded Context Name:"), c);

        contextNameField = new JBTextField();
        contextNameField.setColumns(30);
        c.gridx = 1; c.weightx = 1.0;
        panel.add(contextNameField, c);

        // ---- Row 1: Template Combo ----------------------------------------------
        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        panel.add(new JLabel("Load Template:"), c);

        templateCombo = new JComboBox<>(templateComboModel);
        templateCombo.setEditable(false);
        // When the user picks a template, overwrite the tree state.
        templateCombo.addActionListener(e -> onTemplateSelected());
        c.gridx = 1; c.weightx = 1.0;
        panel.add(templateCombo, c);

        // ---- Row 2: Save as Template button -------------------------------------
        JButton saveButton = new JButton("Save as Template");
        saveButton.addActionListener(e -> onSaveAsTemplate());
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.WEST;
        panel.add(saveButton, c);
        c.gridwidth = 1; // reset
        c.fill = GridBagConstraints.HORIZONTAL;

        // ---- Row 3: CheckboxTree ------------------------------------------------
        checkboxTree = buildCheckboxTree();
        JBScrollPane scrollPane = new JBScrollPane(checkboxTree);
        scrollPane.setPreferredSize(new java.awt.Dimension(400, 300));

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        c.weightx = 1.0; c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        panel.add(scrollPane, c);

        return panel;
    }

    // -------------------------------------------------------------------------
    // DialogWrapper — doValidate
    // -------------------------------------------------------------------------

    /**
     * Called by the platform on every keystroke and before the OK button is accepted.
     *
     * <p>Syncs the tree widget state into {@link #treeModel} first, then delegates
     * entirely to {@link TemplateValidator} — no validation logic lives here.
     *
     * @return {@code null} if valid; a {@link ValidationInfo} describing the first error
     *         otherwise. The platform disables OK and shows the message inline.
     */
    @Override
    @Nullable
    protected ValidationInfo doValidate() {
        syncTreeToModel();
        ValidationResult result = TemplateValidator.validate(contextNameField.getText(), treeModel);

        if (result.isValid()) return null;

        // Pin name errors to the text field so the IDE highlights it.
        ValidationResult nameCheck = TemplateValidator.validateContextName(contextNameField.getText());
        if (!nameCheck.isValid()) {
            return new ValidationInfo(nameCheck.firstError(), contextNameField);
        }

        // Selection error — no specific component to pin to.
        return new ValidationInfo(result.firstError());
    }

    // -------------------------------------------------------------------------
    // Public accessors (consumed by Phase 4 Action)
    // -------------------------------------------------------------------------

    /**
     * Returns the trimmed Bounded Context name entered by the user.
     *
     * <p>Only call this after {@link #showAndGet()} returns {@code true}.
     */
    @NotNull
    public String getContextName() {
        return contextNameField.getText().strip();
    }

    /**
     * Syncs the tree widget state into the domain model and returns it.
     *
     * <p>Only call this after {@link #showAndGet()} returns {@code true}.
     */
    @NotNull
    public DddTreeModel getTreeModel() {
        syncTreeToModel();
        return treeModel;
    }

    // -------------------------------------------------------------------------
    // Tree construction
    // -------------------------------------------------------------------------

    /**
     * Builds a {@link CheckboxTree} whose hierarchy mirrors the {@link Layer} / {@link Node}
     * enum structure and whose initial check state matches the current {@link #treeModel}.
     */
    private CheckboxTree buildCheckboxTree() {
        treeRoot = new CheckedTreeNode("DDD Structure");

        for (Layer layer : Layer.values()) {
            CheckedTreeNode layerNode = new CheckedTreeNode(layer.name());
            for (Node node : DddTreeModel.nodesForLayer(layer)) {
                CheckedTreeNode leafNode = new CheckedTreeNode(node);
                leafNode.setChecked(treeModel.isSelected(node));
                layerNode.add(leafNode);
            }
            treeRoot.add(layerNode);
        }

        CheckboxTree tree = new CheckboxTree(buildCellRenderer(), treeRoot);

        // Expand all layers so the user sees the full structure immediately.
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }

        return tree;
    }

    /**
     * Builds a cell renderer that shows friendly names for both layer headers and leaf nodes.
     *
     * <ul>
     *   <li>Layer nodes display the layer name in title-case (e.g. "Domain").</li>
     *   <li>Leaf nodes display {@link Node#directoryName()} (e.g. "entities") so the user
     *       sees the actual directory that will be created.</li>
     * </ul>
     */
    private CheckboxTree.CheckboxTreeCellRenderer buildCellRenderer() {
        return new CheckboxTree.CheckboxTreeCellRenderer() {
            @Override
            public void customizeRenderer(
                    javax.swing.JTree tree,
                    Object value,
                    boolean selected,
                    boolean expanded,
                    boolean leaf,
                    int row,
                    boolean hasFocus) {

                if (!(value instanceof DefaultMutableTreeNode treeNode)) return;
                Object userObject = treeNode.getUserObject();

                if (userObject instanceof Node node) {
                    // Leaf: show the directory name that will be generated.
                    getTextRenderer().append(node.directoryName(), SimpleTextAttributes.REGULAR_ATTRIBUTES);
                    getTextRenderer().setToolTipText("Generates: " + node.layer().name().toLowerCase()
                            + "/" + node.directoryName() + "/");
                } else if (userObject instanceof String label) {
                    // Layer header: convert DOMAIN → "Domain".
                    String display = label.charAt(0) + label.substring(1).toLowerCase();
                    getTextRenderer().append(display, SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES);
                }
            }
        };
    }

    // -------------------------------------------------------------------------
    // Tree ↔ model synchronisation helpers
    // -------------------------------------------------------------------------

    /**
     * Reads the checked state of every leaf {@link CheckedTreeNode} from the tree widget
     * and writes it into {@link #treeModel}.
     *
     * <p>Must be called before any code that reads {@code treeModel} to ensure the model
     * reflects the latest widget state (tree widgets do not push changes automatically).
     */
    private void syncTreeToModel() {
        if (treeRoot == null) return;
        Enumeration<?> layerEnum = treeRoot.children();
        while (layerEnum.hasMoreElements()) {
            Object layerObj = layerEnum.nextElement();
            if (!(layerObj instanceof CheckedTreeNode layerNode)) continue;

            Enumeration<?> leafEnum = layerNode.children();
            while (leafEnum.hasMoreElements()) {
                Object leafObj = leafEnum.nextElement();
                if (!(leafObj instanceof CheckedTreeNode leafNode)) continue;
                if (!(leafNode.getUserObject() instanceof Node node)) continue;
                treeModel.setSelected(node, leafNode.isChecked());
            }
        }
    }

    /**
     * Reads the selected nodes from {@link #treeModel} and pushes the checked state into
     * every leaf {@link CheckedTreeNode}, then repaints the tree.
     *
     * <p>Called when the user selects a saved template from the combo.
     */
    private void applyModelToTree() {
        if (treeRoot == null) return;
        Enumeration<?> layerEnum = treeRoot.children();
        while (layerEnum.hasMoreElements()) {
            Object layerObj = layerEnum.nextElement();
            if (!(layerObj instanceof CheckedTreeNode layerNode)) continue;

            Enumeration<?> leafEnum = layerNode.children();
            while (leafEnum.hasMoreElements()) {
                Object leafObj = leafEnum.nextElement();
                if (!(leafObj instanceof CheckedTreeNode leafNode)) continue;
                if (!(leafNode.getUserObject() instanceof Node node)) continue;
                leafNode.setChecked(treeModel.isSelected(node));
            }
        }
        // Notify the Swing tree model so CheckboxTree repaints parent tri-state icons.
        if (checkboxTree != null) {
            ((DefaultTreeModel) checkboxTree.getModel()).reload(treeRoot);
            // Re-expand all rows after reload collapses them.
            for (int i = 0; i < checkboxTree.getRowCount(); i++) {
                checkboxTree.expandRow(i);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Event handlers
    // -------------------------------------------------------------------------

    /**
     * Fires when the user selects a template from the combo.
     * Overwrites the tree state with the template's saved node selection.
     */
    private void onTemplateSelected() {
        templateComboModel.getSelectedTemplate().ifPresent(dto -> {
            treeModel = dto.toModel();
            applyModelToTree();
        });
    }

    /**
     * Fires when the user clicks "Save as Template".
     *
     * <p>Validates the context name (name field doubles as the template name), syncs the
     * tree into the model, persists via {@link DddTemplateSettings}, and refreshes the combo.
     */
    private void onSaveAsTemplate() {
        String name = contextNameField.getText().strip();
        ValidationResult nameResult = TemplateValidator.validateContextName(name);
        if (!nameResult.isValid()) {
            Messages.showErrorDialog(
                    getRootPane(),
                    nameResult.firstError(),
                    "Cannot Save Template");
            contextNameField.requestFocusInWindow();
            return;
        }

        syncTreeToModel();
        ValidationResult selectionResult = TemplateValidator.validateSelection(treeModel);
        if (!selectionResult.isValid()) {
            Messages.showErrorDialog(
                    getRootPane(),
                    selectionResult.firstError(),
                    "Cannot Save Template");
            return;
        }

        DddTemplateSettings.getInstance().saveTemplate(name, treeModel);
        templateComboModel.reload();

        Messages.showInfoMessage(
                getRootPane(),
                "Template \"" + name + "\" saved successfully.",
                "Template Saved");
    }
}
