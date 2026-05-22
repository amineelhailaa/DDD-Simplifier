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
import com.yourname.dddplugin.core.DddTreeModel.DddTreeNode;
import com.yourname.dddplugin.core.TemplateValidator;
import com.yourname.dddplugin.core.TemplateValidator.ValidationResult;
import com.yourname.dddplugin.persistence.DddTemplateSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Enumeration;

public class DddWizardDialog extends DialogWrapper {

    private JBTextField contextNameField;
    private JBTextField templateNameField;
    private JCheckBox createJavaFilesCheckBox;
    private JComboBox<String> templateCombo;
    private CheckboxTree checkboxTree;
    private CheckedTreeNode treeRoot;

    private DddTreeModel treeModel;
    private TemplateComboModel templateComboModel;

    public DddWizardDialog(@Nullable Project project) {
        super(project);
        setTitle("New DDD Bounded Context");
        setOKButtonText("Generate");
        treeModel = new DddTreeModel();
        templateComboModel = new TemplateComboModel(DddTemplateSettings.getInstance());
        init();
    }

    @Override
    @Nullable
    protected JComponent createCenterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 4, 4, 4);

        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(new JLabel("Bounded Context Name:"), c);
        contextNameField = new JBTextField();
        contextNameField.setColumns(30);
        c.gridx = 1; c.weightx = 1.0;
        panel.add(contextNameField, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        panel.add(new JLabel("Template Name:"), c);
        templateNameField = new JBTextField();
        templateNameField.setColumns(30);
        c.gridx = 1; c.weightx = 1.0;
        panel.add(templateNameField, c);

        c.gridx = 0; c.gridy = 2; c.weightx = 0;
        panel.add(new JLabel("Load Template:"), c);
        templateCombo = new JComboBox<>(templateComboModel);
        templateCombo.setEditable(false);
        templateCombo.addActionListener(e -> onTemplateSelected());
        c.gridx = 1; c.weightx = 1.0;
        panel.add(templateCombo, c);

        createJavaFilesCheckBox = new JCheckBox("Create Java files", true);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; c.weightx = 0;
        panel.add(createJavaFilesCheckBox, c);
        c.gridwidth = 1;

        JPanel buttons = new JPanel();
        JButton addButton = new JButton("Add Folder");
        JButton renameButton = new JButton("Rename");
        JButton removeButton = new JButton("Remove");
        JButton upButton = new JButton("Move Up");
        JButton downButton = new JButton("Move Down");
        JButton saveButton = new JButton("Save Template");
        addButton.addActionListener(e -> onAddFolder());
        renameButton.addActionListener(e -> onRenameFolder());
        removeButton.addActionListener(e -> onRemoveFolder());
        upButton.addActionListener(e -> onMoveUp());
        downButton.addActionListener(e -> onMoveDown());
        saveButton.addActionListener(e -> onSaveTemplate());
        buttons.add(addButton);
        buttons.add(renameButton);
        buttons.add(removeButton);
        buttons.add(upButton);
        buttons.add(downButton);
        buttons.add(saveButton);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(buttons, c);
        c.gridwidth = 1;

        checkboxTree = buildCheckboxTree();
        JBScrollPane scrollPane = new JBScrollPane(checkboxTree);
        scrollPane.setPreferredSize(new java.awt.Dimension(520, 360));
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.weightx = 1.0; c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        panel.add(scrollPane, c);

        return panel;
    }

    @Override
    @Nullable
    protected ValidationInfo doValidate() {
        syncTreeToModel();
        ValidationResult result = TemplateValidator.validate(contextNameField.getText(), treeModel);
        if (result.isValid()) return null;
        ValidationResult nameCheck = TemplateValidator.validateContextName(contextNameField.getText());
        if (!nameCheck.isValid()) return new ValidationInfo(nameCheck.firstError(), contextNameField);
        return new ValidationInfo(result.firstError());
    }

    @NotNull
    public String getContextName() {
        return contextNameField.getText().strip();
    }

    @NotNull
    public DddTreeModel getTreeModel() {
        syncTreeToModel();
        return treeModel;
    }

    public boolean isCreateJavaFilesSelected() {
        return createJavaFilesCheckBox.isSelected();
    }

    private CheckboxTree buildCheckboxTree() {
        treeRoot = toSwingNode(treeModel.root());
        CheckboxTree tree = new CheckboxTree(buildCellRenderer(), treeRoot);
        expandAll(tree);
        return tree;
    }

    private CheckedTreeNode toSwingNode(DddTreeNode modelNode) {
        CheckedTreeNode swingNode = new CheckedTreeNode(modelNode);
        swingNode.setChecked(modelNode.selected());
        for (DddTreeNode child : modelNode.children()) {
            swingNode.add(toSwingNode(child));
        }
        return swingNode;
    }

    private CheckboxTree.CheckboxTreeCellRenderer buildCellRenderer() {
        return new CheckboxTree.CheckboxTreeCellRenderer() {
            @Override
            public void customizeRenderer(javax.swing.JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
                if (!(value instanceof DefaultMutableTreeNode treeNode)) return;
                Object userObject = treeNode.getUserObject();
                if (userObject instanceof DddTreeNode node) {
                    String suffix = node.pathSegment().isBlank() ? "" : "  (" + node.pathSegment() + ")";
                    getTextRenderer().append(node.name() + suffix,
                            node.custom() ? SimpleTextAttributes.REGULAR_ITALIC_ATTRIBUTES : SimpleTextAttributes.REGULAR_ATTRIBUTES);
                }
            }
        };
    }

    private void syncTreeToModel() {
        if (treeRoot == null) return;
        syncNode(treeRoot);
    }

    private void syncNode(CheckedTreeNode swingNode) {
        Object userObject = swingNode.getUserObject();
        if (userObject instanceof DddTreeNode modelNode) {
            modelNode.setSelected(swingNode.isChecked());
        }
        Enumeration<?> children = swingNode.children();
        while (children.hasMoreElements()) {
            syncNode((CheckedTreeNode) children.nextElement());
        }
    }

    private void rebuildTree() {
        treeRoot = toSwingNode(treeModel.root());
        checkboxTree.setModel(new DefaultTreeModel(treeRoot));
        expandAll(checkboxTree);
    }

    private void expandAll(CheckboxTree tree) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
    }

    private DddTreeNode selectedModelNode() {
        TreePath path = checkboxTree.getSelectionPath();
        if (path == null) return treeModel.root();
        Object last = path.getLastPathComponent();
        if (!(last instanceof CheckedTreeNode checkedNode)) return treeModel.root();
        Object userObject = checkedNode.getUserObject();
        return userObject instanceof DddTreeNode node ? node : treeModel.root();
    }

    private void onAddFolder() {
        syncTreeToModel();
        String name = Messages.showInputDialog(getRootPane(), "Folder name:", "Add Folder", Messages.getQuestionIcon());
        if (name == null || name.isBlank()) return;
        treeModel.addChild(selectedModelNode(), name);
        rebuildTree();
    }

    private void onRenameFolder() {
        syncTreeToModel();
        DddTreeNode node = selectedModelNode();
        if (node == treeModel.root()) return;
        String name = Messages.showInputDialog(getRootPane(), "Folder name:", "Rename Folder", Messages.getQuestionIcon(), node.name(), null);
        if (name == null || name.isBlank()) return;
        node.rename(name);
        rebuildTree();
    }

    private void onRemoveFolder() {
        syncTreeToModel();
        treeModel.remove(selectedModelNode());
        rebuildTree();
    }

    private void onMoveUp() {
        syncTreeToModel();
        treeModel.moveUp(selectedModelNode());
        rebuildTree();
    }

    private void onMoveDown() {
        syncTreeToModel();
        treeModel.moveDown(selectedModelNode());
        rebuildTree();
    }

    private void onTemplateSelected() {
        templateComboModel.getSelectedTemplate().ifPresent(dto -> {
            treeModel = dto.toModel();
            templateNameField.setText(dto.name);
            createJavaFilesCheckBox.setSelected(dto.createJavaFiles);
            rebuildTree();
        });
    }

    private void onSaveTemplate() {
        String templateName = templateNameField.getText().strip();
        ValidationResult templateNameResult = TemplateValidator.validateTemplateName(templateName);
        if (!templateNameResult.isValid()) {
            Messages.showErrorDialog(getRootPane(), templateNameResult.firstError(), "Cannot Save Template");
            templateNameField.requestFocusInWindow();
            return;
        }
        syncTreeToModel();
        ValidationResult selectionResult = TemplateValidator.validateSelection(treeModel);
        if (!selectionResult.isValid()) {
            Messages.showErrorDialog(getRootPane(), selectionResult.firstError(), "Cannot Save Template");
            return;
        }
        DddTemplateSettings.getInstance().saveTemplate(templateName, treeModel, createJavaFilesCheckBox.isSelected());
        templateComboModel.reload();
        Messages.showInfoMessage(getRootPane(), "Template \"" + templateName + "\" saved successfully.", "Template Saved");
    }
}
