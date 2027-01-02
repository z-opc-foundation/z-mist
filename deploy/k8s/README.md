# z-mist k8s 部署资产

本目录只提供可复现的部署清单：**不代跑、不改生产集群**。镜像构建后按 lead 仓 `006_部署方案/012_镜像供给纪律.md` 导入目标节点 containerd，并经 z-ops 通道发布。

当前清单镜像 tag 为 `z-mist:20270102-73427b9bfd`（以下单时的 main sha 生成）；在构建镜像后按最终 main sha 更新 tag 再导入，清单与节点 containerd 标签必须逐字一致。

## 端口（NodePort → 容器）

- `http`: `32105 -> 8080`

## 需预先创建的 Secret（只列 key 名，不含明文值）

- `z-mist-db`: `host, port, database, username, password`
- `z-mist-secret`: `master-key`

## 备注

- `z-mist-admin` 通过 classifier `exec` 额外产出 fat jar（普通 library jar 保持不动）。
- `z-mist-secret.master-key` 必须与线上既有主密钥一致（环境变量 `Z_MIST_MASTER_KEY`）。
