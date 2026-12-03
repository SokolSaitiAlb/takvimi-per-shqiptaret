package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import com.example.data.repository.ProphetTreeNode
import com.example.data.repository.ProphetTreeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProphetTreeViewModel : ViewModel() {
    private val repository = ProphetTreeRepository()

    private val _nodes = MutableStateFlow<List<ProphetTreeNode>>(emptyList())
    val nodes: StateFlow<List<ProphetTreeNode>> = _nodes.asStateFlow()

    private val _selectedProphet = MutableStateFlow<ProphetTreeNode?>(null)
    val selectedProphet: StateFlow<ProphetTreeNode?> = _selectedProphet.asStateFlow()

    init {
        _nodes.value = repository.getProphetTree()
        _selectedProphet.value = _nodes.value.firstOrNull { it.id == "muhammad" }
    }

    fun selectProphet(id: String) {
        _selectedProphet.value = _nodes.value.find { it.id == id }
    }
}
