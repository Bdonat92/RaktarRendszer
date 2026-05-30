package hu.borota.voiceclient.ui

import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.InventoryCategory
import hu.borota.voiceclient.InventoryCategoryRows
import hu.borota.voiceclient.InventoryProduct
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentInventoryBinding
import hu.borota.voiceclient.databinding.ItemInventoryCategoryBinding
import hu.borota.voiceclient.databinding.ItemInventoryProductBinding
import java.util.Locale
import java.util.concurrent.Executors

class InventoryFragment : Fragment() {
    private var _binding: FragmentInventoryBinding? = null
    private val binding get() = _binding!!
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var sessionStore: SessionStore

    private var categories: List<InventoryCategory> = emptyList()
    private var selectedCategoryId = 0
    private var mode = "priced"
    private var searchQuery = ""
    private var searchRunnable: Runnable? = null

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var productAdapter: ProductAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentInventoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        categoryAdapter = CategoryAdapter { id ->
            selectedCategoryId = id
            categoryAdapter.selectedId = id
            loadProducts()
        }
        productAdapter = ProductAdapter(mode)
        binding.inventoryCategoryList.layoutManager = LinearLayoutManager(requireContext())
        binding.inventoryCategoryList.adapter = categoryAdapter
        binding.inventoryProductList.layoutManager = LinearLayoutManager(requireContext())
        binding.inventoryProductList.adapter = productAdapter

        binding.inventoryModePricedBtn.setOnClickListener { setMode("priced") }
        binding.inventoryModeQtyBtn.setOnClickListener { setMode("qty") }
        binding.inventoryRefreshBtn.setOnClickListener { reloadAll() }

        binding.inventorySearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty().trim()
                searchRunnable?.let { binding.inventorySearchInput.removeCallbacks(it) }
                searchRunnable = Runnable { loadProducts() }
                binding.inventorySearchInput.postDelayed(searchRunnable!!, 350)
            }
        })

        setMode("priced")
        reloadAll()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) {
        sessionStore.token.ifBlank { null }
    }

    private fun setMode(newMode: String) {
        mode = newMode
        val priced = mode == "priced"
        binding.inventoryModePricedBtn.isEnabled = !priced
        binding.inventoryModeQtyBtn.isEnabled = priced
        productAdapter.mode = mode
        loadProducts()
    }

    private fun reloadAll() {
        binding.inventorySummaryText.text = getString(R.string.inventory_loading)
        executor.execute {
            try {
                val cats = api().getInventoryCategories()
                requireActivity().runOnUiThread {
                    categories = cats
                    val rows = InventoryCategoryRows.buildFlat(cats)
                    categoryAdapter.submit(rows, selectedCategoryId)
                    loadProducts()
                }
            } catch (_: Exception) {
                requireActivity().runOnUiThread {
                    binding.inventorySummaryText.text = getString(R.string.inventory_load_error)
                }
            }
        }
    }

    private fun loadProducts() {
        binding.inventorySummaryText.text = getString(R.string.inventory_loading)
        executor.execute {
            try {
                val result = api().getInventoryProducts(selectedCategoryId, searchQuery, mode)
                requireActivity().runOnUiThread {
                    productAdapter.submit(result.items)
                    binding.inventoryEmptyText.isVisible = result.items.isEmpty()
                    binding.inventorySummaryText.text = if (mode == "priced") {
                        getString(
                            R.string.inventory_summary_priced,
                            result.items.size,
                            String.format(Locale("hu", "HU"), "%,.0f", result.totalNetto)
                        )
                    } else {
                        getString(R.string.inventory_summary_qty, result.items.size)
                    }
                }
            } catch (_: Exception) {
                requireActivity().runOnUiThread {
                    binding.inventorySummaryText.text = getString(R.string.inventory_load_error)
                }
            }
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }

    private class CategoryAdapter(private val onSelect: (Int) -> Unit) :
        RecyclerView.Adapter<CategoryAdapter.Holder>() {
        private var rows: List<InventoryCategoryRows.Row> = emptyList()
        var selectedId = 0

        fun submit(rows: List<InventoryCategoryRows.Row>, selectedId: Int) {
            this.rows = rows
            this.selectedId = selectedId
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemInventoryCategoryBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return Holder(binding)
        }

        override fun getItemCount(): Int = rows.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.bind(rows[position], selectedId, onSelect)
        }

        class Holder(private val binding: ItemInventoryCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(row: InventoryCategoryRows.Row, selectedId: Int, onSelect: (Int) -> Unit) {
                val pad = (12 + row.depth * 18).coerceAtMost(120)
                binding.categoryName.setPadding(pad, binding.categoryName.paddingTop, 12, binding.categoryName.paddingBottom)
                binding.categoryName.text = row.category.name
                val selected = row.category.id == selectedId
                binding.categoryName.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
                binding.categoryName.alpha = if (selected) 1f else 0.88f
                binding.root.setOnClickListener { onSelect(row.category.id) }
            }
        }
    }

    private class ProductAdapter(var mode: String) : RecyclerView.Adapter<ProductAdapter.Holder>() {
        private var items: List<InventoryProduct> = emptyList()

        fun submit(list: List<InventoryProduct>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemInventoryProductBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return Holder(binding)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.bind(items[position], mode)
        }

        class Holder(private val binding: ItemInventoryProductBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(item: InventoryProduct, mode: String) {
                binding.productName.text = item.name
                if (mode == "qty") {
                    binding.productSupplier.visibility = View.GONE
                    val unit = item.unit.ifBlank { "db" }
                    binding.productDetails.text = binding.root.context.getString(
                        R.string.inventory_product_qty_line,
                        formatNum(item.quantity),
                        unit
                    )
                } else {
                    binding.productSupplier.visibility = View.VISIBLE
                    binding.productSupplier.text = item.supplier.ifBlank { "—" }
                    val unit = item.unit.ifBlank { "db" }
                    binding.productDetails.text = binding.root.context.getString(
                        R.string.inventory_product_priced_line,
                        formatNum(item.quantity),
                        unit,
                        formatNum(item.netPrice),
                        formatNum(item.grossPrice),
                        formatNum(item.lineNetTotal)
                    )
                }
            }

            private fun formatNum(v: Double): String =
                String.format(Locale("hu", "HU"), "%,.2f", v)
        }
    }
}
