package com.delfim.tikebar

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.delfim.tikebar.asaas.AsaasConfig
import com.delfim.tikebar.databinding.ActivityConfiguracoesBinding
import com.delfim.tikebar.mercadopago.MercadoPagoConfig
import com.delfim.tikebar.sessao.Sessao
import com.delfim.tikebar.util.AppConfig
import com.delfim.tikebar.util.GatewayPix

class ConfiguracoesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConfiguracoesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Sessao.ehAdmin()) {
            finish()
            return
        }

        binding = ActivityConfiguracoesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Configurações"

        carregarValoresAtuais()

        binding.radioGroupGateway.setOnCheckedChangeListener { _, checkedId ->
            val gateway = if (checkedId == binding.radioMercadoPago.id) GatewayPix.MERCADOPAGO else GatewayPix.ASAAS
            AppConfig.salvarGatewayPadrao(this, gateway)
        }

        binding.btnSalvarAsaas.setOnClickListener { salvarAsaas() }
        binding.btnSalvarMp.setOnClickListener { salvarMercadoPago() }
        binding.btnSalvarTaxa.setOnClickListener { salvarTaxaServico() }
    }

    private fun carregarValoresAtuais() {
        binding.switchAsaasProducao.isChecked = AsaasConfig.ambienteProducao(this)
        AsaasConfig.apiKey(this)?.let { binding.edtAsaasApiKey.setText(it) }
        atualizarStatusAsaas()

        MercadoPagoConfig.accessToken(this)?.let { binding.edtMpAccessToken.setText(it) }
        atualizarStatusMp()

        when (AppConfig.gatewayPadrao(this)) {
            GatewayPix.ASAAS -> binding.radioAsaas.isChecked = true
            GatewayPix.MERCADOPAGO -> binding.radioMercadoPago.isChecked = true
        }

        val taxa = AppConfig.taxaServicoPercentual(this)
        binding.edtTaxaServico.setText(if (taxa == 0.0) "" else taxa.toString())
    }

    private fun salvarAsaas() {
        val chave = binding.edtAsaasApiKey.text.toString().trim()
        if (chave.isEmpty()) {
            Toast.makeText(this, "Informe a chave de API do Asaas.", Toast.LENGTH_SHORT).show()
            return
        }
        AsaasConfig.salvarApiKey(this, chave, binding.switchAsaasProducao.isChecked)
        Toast.makeText(this, "Chave do Asaas salva.", Toast.LENGTH_SHORT).show()
        atualizarStatusAsaas()
    }

    private fun salvarMercadoPago() {
        val token = binding.edtMpAccessToken.text.toString().trim()
        if (token.isEmpty()) {
            Toast.makeText(this, "Informe o Access Token do Mercado Pago.", Toast.LENGTH_SHORT).show()
            return
        }
        MercadoPagoConfig.salvarAccessToken(this, token)
        Toast.makeText(this, "Token do Mercado Pago salvo.", Toast.LENGTH_SHORT).show()
        atualizarStatusMp()
    }

    private fun salvarTaxaServico() {
        val percentual = binding.edtTaxaServico.text.toString().replace(",", ".").toDoubleOrNull() ?: 0.0
        AppConfig.salvarTaxaServico(this, percentual)
        Toast.makeText(this, "Taxa de serviço salva.", Toast.LENGTH_SHORT).show()
    }

    private fun atualizarStatusAsaas() {
        binding.txtStatusAsaas.text = if (AsaasConfig.estaConfigurado(this)) {
            "Status: configurado (${if (AsaasConfig.ambienteProducao(this)) "produção" else "sandbox"})"
        } else {
            "Status: chave não configurada."
        }
    }

    private fun atualizarStatusMp() {
        binding.txtStatusMp.text = if (MercadoPagoConfig.estaConfigurado(this)) {
            "Status: configurado (${if (MercadoPagoConfig.ehAmbienteTeste(this)) "teste" else "produção"})"
        } else {
            "Status: token não configurado."
        }
    }
}
