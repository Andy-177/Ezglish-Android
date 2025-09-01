# Ezglish-Android
这是Ezglish的Android版本，背单词一共有两种模式：顺序模式和随机模式。顺序模式按单词表顺序来进行背诵，随机模式会随机选单词来背诵。一个单词背1遍正确就加1分，如果一个单词共计4分，则将这个单词判定为已掌握，如果背错一边则扣一分，直到分数为0位置。

Ezglish会自动生成下面的配置文件以及一个空白单词表：
```
{
    "dictionary": "dictionary.txt",
    "num_words": 10
}
```
Ezglish所有文件的储存路径为`/storage/emulated/0/Android/data/craft.ezglish.andy/files/Ezglish`，请将单词表放在这个目录下

dictionary是想选择的单词表

num_worlds是每轮共要背多少单词，建议10~15个
# 单词表
原作者：`https://github.com/KyleBing/english-vocabulary`

Fork：`https://github.com/Andy-177/english-vocabulary`


