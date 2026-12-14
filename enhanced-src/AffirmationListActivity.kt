package com.affirmations.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.affirmations.R
import com.affirmations.model.AffirmationModel
import com.affirmations.storage.AffirmationStorage
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class AffirmationListActivity : AppCompatActivity() {

    private lateinit var adapter: AffirmationAdapter
    private lateinit var addButton: MaterialButton
    private lateinit var importButton: MaterialButton
    private lateinit var exportButton: MaterialButton

    private val storage: AffirmationStorage by lazy {
        AffirmationStorage.getInstance(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_affirmation_list)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        addButton = findViewById(R.id.addButton)
        importButton = findViewById(R.id.importButton)
        exportButton = findViewById(R.id.exportButton)

        setupRecyclerView(recyclerView)
        setupButtons()
        refreshList()
    }

    private fun setupRecyclerView(recyclerView: RecyclerView) {
        adapter = AffirmationAdapter(mutableListOf()) { affirmation, action ->
            when (action) {
                AffirmationAction.EDIT -> showEditDialog(affirmation)
                AffirmationAction.DELETE -> showDeleteDialog(affirmation)
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupButtons() {
        addButton.setOnClickListener { showAddDialog() }
        importButton.setOnClickListener { showImportDialog() }
        exportButton.setOnClickListener { shareExport() }
    }

    private fun refreshList() {
        val affirmations = storage.getAllAffirmations()
        adapter.updateData(affirmations)
    }

    private fun showAddDialog() {
        val editText = EditText(this)
        editText.hint = "Enter your affirmation..."
        editText.setTextSize(18f)

        AlertDialog.Builder(this)
            .setTitle("Add New Affirmation")
            .setView(editText)
            .setPositiveButton("Add") { _, _ ->
                val text = editText.text.toString().trim()
                if (text.isNotEmpty()) {
                    val affirmation = AffirmationModel(text)
                    if (storage.addAffirmation(affirmation)) {
                        Toast.makeText(this, "Affirmation added!", Toast.LENGTH_SHORT).show()
                        refreshList()
                    } else {
                        Toast.makeText(this, "Affirmation already exists", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog(affirmation: AffirmationModel) {
        val editText = EditText(this)
        editText.hint = "Edit your affirmation..."
        editText.setTextSize(18f)
        editText.setText(affirmation.text)
        editText.setSelection(affirmation.text.length)

        AlertDialog.Builder(this)
            .setTitle("Edit Affirmation")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val newText = editText.text.toString().trim()
                if (newText.isNotEmpty() && newText != affirmation.text) {
                    if (storage.editAffirmation(affirmation.text, newText)) {
                        Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show()
                        refreshList()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteDialog(affirmation: AffirmationModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Affirmation?")
            .setMessage("Are you sure you want to delete:\n\"${affirmation.text}\"")
            .setPositiveButton("Delete") { _, _ ->
                if (storage.deleteAffirmation(affirmation)) {
                    Toast.makeText(this, "Deleted!", Toast.LENGTH_SHORT).show()
                    refreshList()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showImportDialog() {
        val editText = EditText(this)
        editText.hint = "Paste affirmations (one per line)"
        editText.setTextSize(18f)
        editText.setHeight(200)
        editText.setPadding(20, 20, 20, 20)

        // Pre-fill with export content
        editText.setText(storage.exportAffirmationsPlainText())

        AlertDialog.Builder(this)
            .setTitle("Import Affirmations")
            .setView(editText)
            .setPositiveButton("Import") { _, _ ->
                val text = editText.text.toString()
                val count = storage.importFromPlainText(text)
                Toast.makeText(this, "Imported $count affirmations", Toast.LENGTH_SHORT).show()
                refreshList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareExport() {
        val shareIntent = android.content.Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "My Affirmations")
            putExtra(Intent.EXTRA_TEXT, storage.exportAffirmationsPlainText())
        }
        startActivity(Intent.createChooser(shareIntent, "Share via"))
    }
}

/** Adapter for affirmation list */
class AffirmationAdapter(
    private var affirmations: List<AffirmationModel>,
    private val onItemClick: (AffirmationModel, AffirmationAction) -> Unit
) : RecyclerView.Adapter<AAffirmationAdapter.AffirmationViewHolder>() {

    enum class AffirmationAction { EDIT, DELETE }

    fun updateData(newData: List<AffirmationModel>) {
        affirmations = newData
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AffirmationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_affirmation, parent, false)
        return AffirmationViewHolder(view)
    }

    override fun onBindViewHolder(holder: AffirmationViewHolder, position: Int) {
        holder.bind(affirmations[position])
    }

    override fun getItemCount(): Int = affirmations.size

    inner class AffirmationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val text = itemView.findViewById<TextView>(R.id.affirmationText)
        private val editButton = itemView.findViewById<ImageButton>(R.id.editButton)
        private val deleteButton = itemView.findViewById<ImageButton>(R.id.deleteButton)

        fun bind(affirmation: AffirmationModel) {
            text.text = affirmation.text

            editButton.setOnClickListener { onItemClick(affirmation, AffirmationAction.EDIT) }
            deleteButton.setOnClickListener { onItemClick(affirmation, AffirmationAction.DELETE) }
        }
    }
}