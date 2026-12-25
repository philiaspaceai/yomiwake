# guru_baca.py <daftar.tsv> <keluar.npy> : makna kata sasaran menurut model guru
import sys, json, numpy as np, torch, time
from transformers import AutoModel, PreTrainedTokenizerFast

torch.set_num_threads(int(sys.argv[3]) if len(sys.argv) > 3 else 4)
D = 'guru/m130/'
tk = PreTrainedTokenizerFast(tokenizer_file=D + 'tokenizer.json')
m = AutoModel.from_pretrained(D, attn_implementation='sdpa', dtype=torch.float32).eval()
L = [l.rstrip('\n').split('\t') for l in open(sys.argv[1])]
X = np.zeros((len(L), 1536), np.float16)
E = tk([x[1] for x in L], add_special_tokens=False, return_offsets_mapping=True)
U = sorted(range(len(L)), key=lambda i: len(E['input_ids'][i]))
t0 = time.time()
for b in range(0, len(U), 64):
    B = U[b : b + 64]
    n = max(len(E['input_ids'][i]) for i in B) + 2
    I = torch.full((len(B), n), 3)
    A = torch.zeros((len(B), n), dtype=torch.long)
    for r, i in enumerate(B):
        s = [1] + E['input_ids'][i] + [2]
        I[r, : len(s)] = torch.tensor(s)
        A[r, : len(s)] = 1
    with torch.inference_mode():
        H = m(input_ids=I, attention_mask=A, output_hidden_states=True).hidden_states
    for r, i in enumerate(B):
        a, z = int(L[i][2]), int(L[i][3])
        q = [j + 1 for j, (x, y) in enumerate(E['offset_mapping'][i]) if x < z and y > a] or [1]
        X[i] = torch.cat([H[8][r, q].mean(0), H[14][r, q].mean(0), H[-1][r, q].mean(0)]).numpy()
    if b % 6400 == 0:
        print(b, round(time.time() - t0), flush=True)
np.save(sys.argv[2], X)
print('selesai', len(L), round(time.time() - t0))
