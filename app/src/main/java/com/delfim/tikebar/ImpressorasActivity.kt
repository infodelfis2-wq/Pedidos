package com.delfim.tikebar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection
import com.delfim.tikebar.databinding.ActivityImpressorasBinding
import com.delfim.tikebar.databinding.ItemImpressoraBinding
import com.delfim.tikebar.print.ImpressoraHelper

class ImpressorasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImpressorasBinding
    private var conexoes: List<BluetoothConnection> = emptyList()
    private lateinit var adapter: ImpressoraAdapter

    private val launcherPermissao = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
        if (concedida) carregarImpressoras() else Toast.makeText(this, "Permissão de Bluetooth necessária.", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImpressorasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Impressoras"

        adapter = ImpressoraAdapter { conexao ->
            ImpressoraHelper.salvarImpressoraSelecionada(this, conexao.device?.address ?: "")
            Toast.makeText(this, "Impressora selecionada.", Toast.LENGTH_SHORT).show()
            adapter.notifyDataSetChanged()
        }
        binding.recyclerImpressoras.layoutManager = LinearLayoutManager(this)
        binding.recyclerImpressoras.adapter = adapter

        binding.btnTestarImpressao.setOnClickListener { imprimirTeste() }

        verificarPermissaoEcarregar()
    }

    private fun verificarPermissaoEcarregar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED
            ) {
                carregarImpressoras()
            } else {
                launcherPermissao.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            carregarImpressoras()
        }
    }

    private fun carregarImpressoras() {
        conexoes = ImpressoraHelper.listarImpressorasPareadas(this)
        adapter.submeter(conexoes)
        if (conexoes.isEmpty()) {
            Toast.makeText(this, "Nenhuma impressora pareada encontrada. Pareie nas configurações do Android.", Toast.LENGTH_LONG).show()
        }
    }

    private fun imprimirTeste() {
        val mac = ImpressoraHelper.impressoraSelecionada(this)
        if (mac == null) {
            Toast.makeText(this, "Selecione uma impressora primeiro.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val comandaTeste = com.delfim.tikebar.data.Comanda(id = 0, identificacao = "TESTE")
            val itemTeste = com.delfim.tikebar.data.ComandaItem(
                comandaId = 0, produtoId = 0, nomeProduto = "Item de teste", precoUnitario = 1.0, quantidade = 1
            )
            ImpressoraHelper.imprimirTique(this, comandaTeste, listOf(itemTeste), 1.0, 1.0, "DINHEIRO")
            Toast.makeText(this, "Teste enviado à impressora.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Falha: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    inner class ImpressoraAdapter(
        private val onSelecionar: (BluetoothConnection) -> Unit
    ) : RecyclerView.Adapter<ImpressoraAdapter.VH>() {

        private var lista: List<BluetoothConnection> = emptyList()

        fun submeter(novaLista: List<BluetoothConnection>) {
            lista = novaLista
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemImpressoraBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(lista[position])

        override fun getItemCount() = lista.size

        inner class VH(private val binding: ItemImpressoraBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(conexao: BluetoothConnection) {
                val device = conexao.device
                binding.txtNome.text = device?.name ?: "Dispositivo desconhecido"
                binding.txtMac.text = device?.address ?: ""
                binding.radioSelecionada.isChecked =
                    ImpressoraHelper.impressoraSelecionada(this@ImpressorasActivity) == device?.address
                binding.root.setOnClickListener { onSelecionar(conexao) }
            }
        }
    }
}
