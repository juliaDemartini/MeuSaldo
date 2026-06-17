package com.example.meusaldo;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText editValor, editBanco;
    private TextView textSaldoGeral, textHistoricoFiltrado, textSaldosPorBanco;
    private LinearLayout layoutHome, layoutHistorico;

    private double saldoGeral = 0.0;
    private String historicoString = "";

    // Memória para o Estorno
    private String ultimoBanco = "";
    private double ultimoValor = 0;
    private boolean ultimaFoiEntrada = true;

    private Map<String, Double> saldosPorBanco = new HashMap<>();
    private Map<String, Double> gastosMensaisPorBanco = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicialização
        editValor = findViewById(R.id.editValor);
        editBanco = findViewById(R.id.editBanco);
        textSaldoGeral = findViewById(R.id.textSaldoGeral);
        textHistoricoFiltrado = findViewById(R.id.textHistoricoFiltrado);
        textSaldosPorBanco = findViewById(R.id.textSaldosPorBanco);
        layoutHome = findViewById(R.id.layoutHome);
        layoutHistorico = findViewById(R.id.layoutHistorico);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        carregarDados();

        // Botões de Entrada e Saída
        findViewById(R.id.btnEntrada).setOnClickListener(v -> processar(true));
        findViewById(R.id.btnSaida).setOnClickListener(v -> processar(false));

        // Botão de Estorno
        findViewById(R.id.btnEstornar).setOnClickListener(v -> estornarUltimo());

        // Botão de Delete
        findViewById(R.id.btnDeletarTudo).setOnClickListener(v -> confirmarExclusao());

        // Navegação entre abas
        bottomNav.setOnNavigationItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_home) {
                layoutHome.setVisibility(View.VISIBLE);
                layoutHistorico.setVisibility(View.GONE);
                return true;
            } else if (item.getItemId() == R.id.nav_extrato) {
                layoutHome.setVisibility(View.GONE);
                layoutHistorico.setVisibility(View.VISIBLE);
                return true;
            }
            return false;
        });
    }

    private void processar(boolean isEntrada) {
        String banco = editBanco.getText().toString().trim().toUpperCase();
        String valorS = editValor.getText().toString();

        if (banco.isEmpty() || valorS.isEmpty()) {
            Toast.makeText(this, "Preencha todos os campos!", Toast.LENGTH_SHORT).show();
            return;
        }

        double valor = Double.parseDouble(valorS);
        double saldoAnteriorBanco = saldosPorBanco.containsKey(banco) ? saldosPorBanco.get(banco) : 0.0;

        // TRAVA DE SEGURANÇA
        if (!isEntrada && valor > saldoAnteriorBanco) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Saldo Insuficiente!")
                    .setMessage("Você não tem R$ " + String.format("%.2f", valor) + " no " + banco +
                            ". \nSaldo disponível: R$ " + String.format("%.2f", saldoAnteriorBanco))
                    .setPositiveButton("Entendido", null)
                    .show();
            return;
        }

        double saldoFinalBanco;
        if (isEntrada) {
            saldoFinalBanco = saldoAnteriorBanco + valor;
        } else {
            saldoFinalBanco = saldoAnteriorBanco - valor;
            double gastoAtual = gastosMensaisPorBanco.containsKey(banco) ? gastosMensaisPorBanco.get(banco) : 0.0;
            gastosMensaisPorBanco.put(banco, gastoAtual + valor);
        }

        saldosPorBanco.put(banco, saldoFinalBanco);
        recalcularPatrimonioTotal();

        ultimoBanco = banco;
        ultimoValor = valor;
        ultimaFoiEntrada = isEntrada;

        // --- BLOCO DE NOTA FISCAL ORGANIZADA ---
        String sinal = isEntrada ? "(+)" : "(-)";
        String tipoTexto = isEntrada ? "ENTRADA" : "SAÍDA  ";

        StringBuilder blocoNota = new StringBuilder();
        blocoNota.append("------------------------------------------\n");
        blocoNota.append(String.format("INSTITUIÇÃO: %s\n", banco));
        blocoNota.append(String.format("  %s %s:    R$%10.2f\n", sinal, tipoTexto, valor));
        blocoNota.append("  ----------------------------------\n");
        blocoNota.append(String.format("  SALDO ANTERIOR:    R$%10.2f\n", saldoAnteriorBanco));
        blocoNota.append(String.format("  SALDO ATUAL:       R$%10.2f\n", saldoFinalBanco));
        blocoNota.append("------------------------------------------\n");

        historicoString = blocoNota.toString() + historicoString;

        atualizarTela();
        salvarDados();

        editValor.setText("");
        editBanco.setText("");
        Toast.makeText(this, "Operação realizada!", Toast.LENGTH_SHORT).show();
    }

    private void recalcularPatrimonioTotal() {
        double soma = 0.0;
        for (Double valor : saldosPorBanco.values()) {
            soma += valor;
        }
        saldoGeral = soma;
    }

    private void atualizarTela() {
        textSaldoGeral.setText(String.format("R$ %.2f", saldoGeral));

        String cabecalho = "==============================\n" +
                "       MEU SALDO LTDA         \n" +
                "       CUPOM FINANCEIRO       \n" +
                "==============================\n";
        textHistoricoFiltrado.setText(cabecalho + historicoString + "\n   OBRIGADO POR USAR O APP!   ");

        StringBuilder resumo = new StringBuilder();
        for (String b : saldosPorBanco.keySet()) {
            double saldo = saldosPorBanco.get(b);
            double totalGasto = gastosMensaisPorBanco.containsKey(b) ? gastosMensaisPorBanco.get(b) : 0.0;

            resumo.append("🏦 ").append(b).append("\n");
            resumo.append("   Saldo Atual: R$ ").append(String.format("%.2f", saldo)).append("\n");
            resumo.append("   Total Gasto: R$ ").append(String.format("%.2f", totalGasto)).append("\n");
            resumo.append("------------------------------\n");
        }
        textSaldosPorBanco.setText(resumo.toString());
    }

    private void salvarDados() {
        SharedPreferences pref = getSharedPreferences("FinanceiroPro", MODE_PRIVATE);
        SharedPreferences.Editor editor = pref.edit();
        editor.putFloat("saldoGeral", (float) saldoGeral);
        editor.putString("historico", historicoString);

        StringBuilder sbSaldos = new StringBuilder();
        for (Map.Entry<String, Double> entry : saldosPorBanco.entrySet()) {
            sbSaldos.append(entry.getKey()).append(":").append(entry.getValue()).append(";");
        }
        editor.putString("mapBancos", sbSaldos.toString());

        StringBuilder sbGastos = new StringBuilder();
        for (Map.Entry<String, Double> entry : gastosMensaisPorBanco.entrySet()) {
            sbGastos.append(entry.getKey()).append(":").append(entry.getValue()).append(";");
        }
        editor.putString("mapGastos", sbGastos.toString());
        editor.apply();
    }

    private void carregarDados() {
        SharedPreferences pref = getSharedPreferences("FinanceiroPro", MODE_PRIVATE);
        saldoGeral = pref.getFloat("saldoGeral", 0.0f);
        historicoString = pref.getString("historico", "");

        String mapSaldosStr = pref.getString("mapBancos", "");
        if (!mapSaldosStr.isEmpty()) {
            for (String reg : mapSaldosStr.split(";")) {
                String[] d = reg.split(":");
                if (d.length == 2) saldosPorBanco.put(d[0], Double.parseDouble(d[1]));
            }
        }

        String mapGastosStr = pref.getString("mapGastos", "");
        if (!mapGastosStr.isEmpty()) {
            for (String reg : mapGastosStr.split(";")) {
                String[] d = reg.split(":");
                if (d.length == 2) gastosMensaisPorBanco.put(d[0], Double.parseDouble(d[1]));
            }
        }
        recalcularPatrimonioTotal();
        atualizarTela();
    }

    private void estornarUltimo() {
        if (ultimoBanco.isEmpty()) {
            Toast.makeText(this, "Nenhuma transação para estornar!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ultimaFoiEntrada) {
            saldoGeral -= ultimoValor;
        } else {
            saldoGeral += ultimoValor;
        }

        double saldoAtual = saldosPorBanco.get(ultimoBanco);
        if (ultimaFoiEntrada) {
            saldosPorBanco.put(ultimoBanco, saldoAtual - ultimoValor);
        } else {
            saldosPorBanco.put(ultimoBanco, saldoAtual + ultimoValor);
            double gastoAtual = gastosMensaisPorBanco.get(ultimoBanco);
            gastosMensaisPorBanco.put(ultimoBanco, gastoAtual - ultimoValor);
        }

        // Removendo o bloco de nota fiscal (procura pela linha de traços longos)
        String divisor = "------------------------------------------\n";
        if (historicoString.contains(divisor)) {
            // Remove o texto entre os dois primeiros divisores (o bloco completo)
            int primeiroDivisor = historicoString.indexOf(divisor);
            int segundoDivisor = historicoString.indexOf(divisor, primeiroDivisor + divisor.length());

            if (segundoDivisor != -1) {
                historicoString = historicoString.substring(segundoDivisor + divisor.length());
            }
        }

        ultimoBanco = "";
        atualizarTela();
        salvarDados();
        Toast.makeText(this, "Transação desfeita!", Toast.LENGTH_SHORT).show();
    }

    private void confirmarExclusao() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Atenção!")
                .setMessage("Deseja apagar tudo?")
                .setPositiveButton("Sim", (dialog, which) -> deletarDadosAbsoluto())
                .setNegativeButton("Não", null)
                .show();
    }

    private void deletarDadosAbsoluto() {
        saldoGeral = 0.0;
        historicoString = "";
        ultimoBanco = "";
        ultimoValor = 0;
        saldosPorBanco.clear();
        gastosMensaisPorBanco.clear();
        atualizarTela();
        salvarDados();
        Toast.makeText(this, "Dados limpos!", Toast.LENGTH_SHORT).show();
    }
}