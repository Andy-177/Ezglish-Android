package craft.ezglish.andy;

import android.app.Activity;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private TextView textView;
    private EditText inputBox;
    private Button button;

    // 文件路径相关
    private File ezglishDir;
    private File configFile;
    private String dictionaryName;
    private File dictionaryFile;
    private File scoresFile;

    // 数据存储
    private Map<String, String> dictionary;
    private List<String> wordOrder; // 保存单词表中的原始顺序
    private Map<String, Integer> scores;
    private JSONObject config;

    // 学习模式和状态
    private String studyMode;
    private int numWords = 10; // 默认值，防止空指针
    private List<String> wordsToStudy;
    private int currentWordIndex;
    private int correctCount;
    private int incorrectCount;
    private List<String> incorrectWords;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化视图
        textView = findViewById(R.id.textview);
        inputBox = findViewById(R.id.inputbox);
        button = findViewById(R.id.buttonview);

        // 初始化数据结构
        dictionary = new HashMap<>();
        wordOrder = new ArrayList<>(); // 初始化顺序列表
        scores = new HashMap<>();
        wordsToStudy = new ArrayList<>();
        incorrectWords = new ArrayList<>();

        try {
            // 初始化文件夹和文件
            initFiles();

            // 加载配置、词典和分数
            loadConfig();
            boolean isDictionaryValid = loadDictionary();
            if (isDictionaryValid) {
                loadScores();
            } else {
                showMessage("单词表格式不合规，未加载分数文件");
            }
        } catch (Exception e) {
            showMessage("初始化失败: " + e.getMessage());
            e.printStackTrace();
        }

        // 初始化界面和按钮事件
        initialize();
    }

    private void initFiles() {
        try {
            // 检查外部存储是否可用
            if (!isExternalStorageWritable()) {
                throw new Exception("外部存储不可用");
            }

            // 获取Android/data/包名目录
            File externalFilesDir = getExternalFilesDir(null);
            if (externalFilesDir == null) {
                throw new Exception("无法访问外部存储目录");
            }

            // 在Android/data/包名目录下创建Ezglish文件夹
            ezglishDir = new File(externalFilesDir, "Ezglish");

            // 创建文件夹（包括任何必要的父文件夹）
            if (!ezglishDir.exists()) {
                boolean created = ezglishDir.mkdirs();
                if (!created) {
                    throw new Exception("无法创建Ezglish文件夹");
                }
            }

            // 配置文件路径
            configFile = new File(ezglishDir, "config.json");

            // 确保单词表文件存在（创建空白文件）
            dictionaryName = "dictionary.txt"; // 默认单词表名称
            dictionaryFile = new File(ezglishDir, dictionaryName);
            if (!dictionaryFile.exists()) {
                dictionaryFile.createNewFile();
                showMessage("已创建空白单词表: " + dictionaryFile.getAbsolutePath() +
                            "\n请按格式添加单词: 单词\t释义");
            }

            // 分数文件路径（暂不创建）
            String scoresFileName = dictionaryName.replace(".txt", ".cfg");
            scoresFile = new File(ezglishDir, scoresFileName);

            showMessage("文件存储路径: " + ezglishDir.getAbsolutePath());

        } catch (Exception e) {
            showMessage("文件初始化错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 检查外部存储是否可写
    private boolean isExternalStorageWritable() {
        String state = Environment.getExternalStorageState();
        return Environment.MEDIA_MOUNTED.equals(state);
    }

    private void loadConfig() {
        try {
            if (!configFile.exists()) {
                generateDefaultConfig();
            }

            // 读取配置文件
            FileInputStream fis = new FileInputStream(configFile);
            BufferedReader br = new BufferedReader(new InputStreamReader(fis));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            br.close();
            fis.close();

            config = new JSONObject(sb.toString());
            dictionaryName = config.getString("dictionary");
            numWords = config.getInt("num_words");

            // 更新词典文件和分数文件路径
            dictionaryFile = new File(ezglishDir, dictionaryName);
            String scoresFileName = dictionaryName.replace(".txt", ".cfg");
            scoresFile = new File(ezglishDir, scoresFileName);

        } catch (Exception e) {
            showMessage("加载配置失败，使用默认设置");
            e.printStackTrace();
            // 使用默认值
            dictionaryName = "dictionary.txt";
            numWords = 10;
            dictionaryFile = new File(ezglishDir, dictionaryName);
            scoresFile = new File(ezglishDir, "dictionary.cfg");
        }
    }

    private void generateDefaultConfig() {
        try {
            JSONObject defaultConfig = new JSONObject();
            defaultConfig.put("dictionary", "dictionary.txt");
            defaultConfig.put("num_words", 10);

            FileOutputStream fos = new FileOutputStream(configFile);
            OutputStreamWriter osw = new OutputStreamWriter(fos, "UTF-8");
            osw.write(defaultConfig.toString(4));
            osw.close();
            fos.close();

        } catch (Exception e) {
            showMessage("生成默认配置失败");
            e.printStackTrace();
        }
    }

    // 加载词典并返回是否有效
    private boolean loadDictionary() {
        // 清空之前的数据
        dictionary.clear();
        wordOrder.clear();
        boolean hasValidEntries = false;

        try {
            if (!dictionaryFile.exists()) {
                return false;
            }

            FileInputStream fis = new FileInputStream(dictionaryFile);
            BufferedReader br = new BufferedReader(new InputStreamReader(fis, "UTF-8"));
            String line;
            int lineNumber = 0;

            while ((line = br.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("\t");
                if (parts.length >= 2) {
                    String word = parts[0].trim();
                    String definition = parts[1].trim();
                    if (!word.isEmpty() && !definition.isEmpty()) {
                        dictionary.put(word, definition);
                        wordOrder.add(word);
                        hasValidEntries = true;
                    } else {
                        showMessage("单词表第" + lineNumber + "行格式无效: 单词或释义为空");
                    }
                } else {
                    showMessage("单词表第" + lineNumber + "行格式无效: 缺少制表符分隔");
                }
            }

            br.close();
            fis.close();

            if (hasValidEntries) {
                showMessage("加载完成，共 " + dictionary.size() + " 个有效单词");
            } else {
                showMessage("单词表中没有有效单词，请检查格式");
            }

        } catch (Exception e) {
            showMessage("加载词典失败");
            e.printStackTrace();
            return false;
        }

        return hasValidEntries;
    }

    private void loadScores() {
        // 先初始化所有单词的分数为0（按单词表顺序）
        for (String word : wordOrder) {
            scores.put(word, 0);
        }

        try {
            // 如果分数文件不存在，暂时不创建
            if (!scoresFile.exists()) {
                return;
            }

            FileInputStream fis = new FileInputStream(scoresFile);
            BufferedReader br = new BufferedReader(new InputStreamReader(fis, "UTF-8"));
            String line;

            // 临时存储从文件中读取的分数
            Map<String, Integer> tempScores = new HashMap<>();

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("=");
                if (parts.length == 2) {
                    String word = parts[0].trim();
                    try {
                        int score = Integer.parseInt(parts[1].trim());
                        tempScores.put(word, score);
                    } catch (NumberFormatException e) {
                        showMessage("分数文件格式错误: " + line);
                    }
                }
            }

            br.close();
            fis.close();

            // 用文件中读取的分数更新，但保持单词表的顺序
            for (String word : wordOrder) {
                if (tempScores.containsKey(word)) {
                    scores.put(word, tempScores.get(word));
                }
            }

        } catch (Exception e) {
            showMessage("加载分数失败");
            e.printStackTrace();
        }
    }

    private void saveScores() {
        // 只有当有有效单词时才创建和保存分数文件
        if (wordOrder.isEmpty()) {
            showMessage("没有有效单词，不保存分数");
            return;
        }

        try {
            // 如果文件不存在，会自动创建
            FileOutputStream fos = new FileOutputStream(scoresFile);
            OutputStreamWriter osw = new OutputStreamWriter(fos, "UTF-8");

            // 按照单词表中的顺序保存分数
            for (String word : wordOrder) {
                osw.write(word + "=" + scores.get(word) + "\n");
            }

            osw.close();
            fos.close();

        } catch (Exception e) {
            showMessage("保存分数失败");
            e.printStackTrace();
        }
    }

    public void initialize() {
        textView.setText("欢迎来到背单词\n请选择模式\n1.顺序模式\n2.乱序模式\n请输入模式编号(1 或 2)");
        button.setText("选择模式");

        button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String input = inputBox.getText().toString().trim();
                    inputBox.setText("");

                    if (input.equals("1")) {
                        studyMode = "sequential";
                        startStudy();
                    } else if (input.equals("2")) {
                        studyMode = "random";
                        startStudy();
                    } else {
                        textView.setText("无效的模式编号！\n请重新输入模式编号(1 或 2)");
                    }
                }
            });
    }

    private void startStudy() {
        // 检查是否有有效单词
        if (dictionary.isEmpty()) {
            textView.setText("词典中没有有效单词，请先按格式添加单词到:\n" + dictionaryFile.getAbsolutePath() +
                             "\n格式示例:\nboat\t n. 小船；轮船 v. 划船");
            button.setText("返回");
            button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        initialize();
                    }
                });
            return;
        }

        // 筛选出分数小于4的单词，保持原始顺序
        List<String> eligibleWords = new ArrayList<>();
        for (String word : wordOrder) { // 按原始顺序遍历
            if (scores.get(word) < 4) {
                eligibleWords.add(word);
            }
        }

        if (eligibleWords.isEmpty()) {
            textView.setText("恭喜你！所有单词都已掌握！");
            button.setText("重新开始");
            button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        initialize();
                    }
                });
            return;
        }

        // 随机模式打乱顺序，顺序模式保持原顺序
        if (studyMode.equals("random")) {
            Collections.shuffle(eligibleWords);
        }

        // 取前numWords个单词
        int wordsCount = Math.min(numWords, eligibleWords.size());
        wordsToStudy = eligibleWords.subList(0, wordsCount);

        // 初始化学习状态
        currentWordIndex = 0;
        correctCount = 0;
        incorrectCount = 0;
        incorrectWords.clear();

        // 显示第一个单词的定义
        showNextWord();
    }

    private void showNextWord() {
        if (currentWordIndex < wordsToStudy.size()) {
            final String currentWord = wordsToStudy.get(currentWordIndex);
            textView.setText("定义: " + dictionary.get(currentWord) + "\n请输入这个单词的拼写:");
            button.setText("提交答案");
            inputBox.setText("");

            button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        checkAnswer(currentWord);
                    }
                });
        } else {
            showSummary();
        }
    }

    private void checkAnswer(String correctWord) {
        String userInput = inputBox.getText().toString().trim();

        if (userInput.equalsIgnoreCase(correctWord)) {
            // 答案正确
            int newScore = Math.min(scores.get(correctWord) + 1, 4);
            scores.put(correctWord, newScore);
            correctCount++;

            if (newScore == 4) {
                textView.setText("正确！\n恭喜，你已经完全记住这个单词了！");
            } else {
                textView.setText("正确！");
            }
        } else {
            // 答案错误
            int newScore = Math.max(scores.get(correctWord) - 1, 0);
            scores.put(correctWord, newScore);
            incorrectCount++;
            incorrectWords.add(correctWord);

            if (newScore == 0) {
                textView.setText("错误！\n正确答案是: " + correctWord + "\n这个单词需要再复习一下。");
            } else {
                textView.setText("错误！\n正确答案是: " + correctWord);
            }
        }

        currentWordIndex++;
        button.setText("下一个");
        inputBox.setText("");

        button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showNextWord();
                }
            });
    }

    private void showSummary() {
        saveScores();

        int totalWords = correctCount + incorrectCount;
        double correctRate = totalWords > 0 ? (correctCount * 100.0) / totalWords : 0;
        double incorrectRate = totalWords > 0 ? (incorrectCount * 100.0) / totalWords : 0;

        StringBuilder summary = new StringBuilder();
        summary.append("本轮总结：\n");
        summary.append("总单词数: ").append(totalWords).append("\n");
        summary.append(String.format("正确单词数: %d (%.2f%%)\n", correctCount, correctRate));
        summary.append(String.format("错误单词数: %d (%.2f%%)\n", incorrectCount, incorrectRate));

        if (!incorrectWords.isEmpty()) {
            summary.append("错误的单词列表:\n");
            for (String word : incorrectWords) {
                summary.append("  - ").append(word).append("\n");
            }
        }

        summary.append("\n当前的背单词任务已经完成！");
        textView.setText(summary.toString());
        button.setText("返回主页");

        button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    initialize();
                }
            });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}

